package ledger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ledger.Model.Account;
import ledger.Model.NewAccount;
import ledger.Model.Page;
import ledger.Model.TransferRequest;
import ledger.Model.TransferResult;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class LedgerTest {
    @TempDir
    Path tmp;
    Ledger ledger;

    @BeforeEach
    void setUp() throws Exception {
        Db db = new Db(tmp.resolve("test.db"));
        Migrations.migrate(db);
        ledger = new Ledger(db);
    }

    long open(String currency, long balance) throws Exception {
        return ledger.createAccount(new NewAccount("owner", currency, balance)).id();
    }

    long balance(long id) throws Exception {
        return ledger.account(id).map(Account::balance).orElseThrow();
    }

    @Test
    void transferMovesMoneyAndKeepsTheTotal() throws Exception {
        long a = open("EUR", 10_000), b = open("EUR", 500);
        var result = ledger.transfer("k1", new TransferRequest(a, b, 2_500, "rent"));
        var done = assertInstanceOf(TransferResult.Done.class, result);
        assertEquals("rent", done.transfer().memo());
        assertEquals(7_500, balance(a));
        assertEquals(3_000, balance(b));
        assertEquals(Map.of("EUR", 10_500L), ledger.audit().totals());
    }

    @Test
    void refusesToOverdrawAndChangesNothing() throws Exception {
        long a = open("EUR", 100), b = open("EUR", 0);
        var result = ledger.transfer("k1", new TransferRequest(a, b, 101, null));
        assertEquals(new TransferResult.InsufficientFunds(100), result);
        assertEquals(100, balance(a));
        assertEquals(0, ledger.audit().transfers());
    }

    @Test
    void refusesMixedCurrenciesAndUnknownAccounts() throws Exception {
        long eur = open("EUR", 100), usd = open("USD", 100);
        assertInstanceOf(TransferResult.CurrencyMismatch.class, ledger.transfer("k1", new TransferRequest(eur, usd, 1, null)));
        assertEquals(new TransferResult.UnknownAccount("to", 999), ledger.transfer("k2", new TransferRequest(eur, 999, 1, null)));
    }

    @Test
    void sameKeySameRequestReplaysSameKeyOtherRequestIsRefused() throws Exception {
        long a = open("EUR", 1_000), b = open("EUR", 0);
        var first = (TransferResult.Done) ledger.transfer("k", new TransferRequest(a, b, 100, null));
        var again = (TransferResult.Done) ledger.transfer("k", new TransferRequest(a, b, 100, null));
        assertEquals(first.transfer(), again.transfer());
        assertTrue(again.replayed());
        assertInstanceOf(TransferResult.KeyReused.class, ledger.transfer("k", new TransferRequest(a, b, 200, null)));
        assertEquals(900, balance(a));
    }

    @Test
    void concurrentTransfersNeitherLoseUpdatesNorOverdraw() throws Exception {
        long[] acc = new long[5];
        for (int i = 0; i < acc.length; i++) acc[i] = open("EUR", 1_000);
        List<Future<?>> futures = new ArrayList<>();
        try (var pool = Executors.newFixedThreadPool(8)) {
            for (int t = 0; t < 8; t++) {
                int thread = t;
                futures.add(pool.submit(() -> {
                    Random rnd = new Random(thread);
                    for (int i = 0; i < 50; i++) {
                        int from = rnd.nextInt(acc.length), to = (from + 1 + rnd.nextInt(acc.length - 1)) % acc.length;
                        ledger.transfer(thread + "-" + i, new TransferRequest(acc[from], acc[to], 1 + rnd.nextInt(300), null));
                    }
                    return null;
                }));
            }
            for (Future<?> f : futures) f.get();                  // rethrows SQLITE_BUSY or any other failure
        }
        assertEquals(Map.of("EUR", 5_000L), ledger.audit().totals());
        for (long id : acc) assertTrue(balance(id) >= 0);
    }

    @Test
    void keysetPagesHaveNoDuplicatesWhileNewTransfersArrive() throws Exception {
        long a = open("EUR", 1_000_000), b = open("EUR", 0);
        for (int i = 0; i < 20; i++) ledger.transfer("old-" + i, new TransferRequest(a, b, 1, null));
        Set<Long> seen = new HashSet<>();
        Long after = null;
        int fresh = 0;
        while (true) {
            Page page = ledger.transfers(null, after, 3).orElseThrow();
            for (var t : page.items()) assertTrue(seen.add(t.id()), "seen twice: " + t.id());
            if (page.next() == null) break;
            after = Long.parseLong(page.next());
            ledger.transfer("new-" + fresh++, new TransferRequest(a, b, 1, null));   // lands at the front
        }
        assertEquals(20, seen.size());
    }

    @Test
    void lastPageHasNoNextCursor() throws Exception {
        long a = open("EUR", 100), b = open("EUR", 0);
        ledger.transfer("k", new TransferRequest(a, b, 1, null));
        assertNull(ledger.transfers(a, null, 5).orElseThrow().next());
    }
}
