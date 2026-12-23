package payvault;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.*;
import java.util.concurrent.*;
import java.util.stream.IntStream;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest
@AutoConfigureMockMvc
@Import(LocalPostgres.class)
class PayVaultApiTest {
    @Autowired MockMvc http;
    @Autowired JdbcClient db;
    @Autowired Ledger ledger;
    @Autowired IdempotentTransfers transfers;
    @Autowired OutboxRelay relay;

    @BeforeEach void seed() {
        db.sql("truncate accounts, ledger_entries, idempotency_keys, outbox").update();
        db.sql("insert into accounts values ('a', 'ana', 1000), ('b', 'bo', 1000)").update();
    }

    private long balance(String id) { return db.sql("select balance_cents from accounts where id = ?").param(id).query(Long.class).single(); }
    private long count(String table) { return db.sql("select count(*) from " + table).query(Long.class).single(); }

    /** Runs all tasks at once and returns how many finished without an exception. */
    private int race(int n, java.util.function.IntConsumer task) throws Exception {
        try (var pool = Executors.newVirtualThreadPerTaskExecutor()) {
            var futures = IntStream.range(0, n).mapToObj(i -> pool.submit(() -> task.accept(i))).toList();
            int ok = 0;
            for (var f : futures) try { f.get(20, TimeUnit.SECONDS); ok++; } catch (ExecutionException e) { /* counted as failed */ }
            return ok;
        }
    }

    private ResultActions send(String user, String key, String from, String to, long cents) throws Exception {
        return http.perform(post("/transfers").with(httpBasic(user, user)).header("Idempotency-Key", key)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"from\":\"%s\",\"to\":\"%s\",\"cents\":%d}".formatted(from, to, cents)));
    }

    // Exercise 2
    @Test void ledgerRowsAddUpToZero() {
        ledger.transfer("t1", new TransferCommand("a", "b", 300));
        assertEquals(700, balance("a"));
        assertEquals(1300, balance("b"));
        assertEquals(2, count("ledger_entries"));
        assertEquals(0, db.sql("select sum(delta_cents) from ledger_entries").query(Long.class).single());
        assertEquals("t1", db.sql("select event_id from outbox").query(String.class).single());
    }
    @Test void aFailedTransferLeavesNoTrace() {
        assertThrows(Errors.InsufficientFunds.class, () -> ledger.transfer("t1", new TransferCommand("a", "b", 1001)));
        assertThrows(Errors.AccountNotFound.class, () -> ledger.transfer("t2", new TransferCommand("a", "nobody", 1)));
        assertEquals(1000, balance("a"));
        assertEquals(0, count("ledger_entries") + count("outbox"));
    }
    @Test void twentyRacingWithdrawalsNeverOverdraw() throws Exception {
        assertEquals(10, race(20, i -> ledger.transfer("t" + i, new TransferCommand("a", "b", 100))));
        assertEquals(0, balance("a"));
        assertEquals(2000, balance("b"));
    }
    @Test void oppositeTransfersDoNotDeadlock() throws Exception {
        assertEquals(60, race(60, i -> ledger.transfer("t" + i, i % 2 == 0 ? new TransferCommand("a", "b", 1) : new TransferCommand("b", "a", 1))));
        assertEquals(1000, balance("a"));
    }

    // Exercise 3
    @Test void youCannotSpendFromAForeignAccount() throws Exception {
        send("bo", "k1", "a", "b", 100).andExpect(status().isNotFound());
        assertEquals(1000, balance("a"));
    }
    @Test void anonymousCallsAreRejected() throws Exception {
        http.perform(post("/transfers")).andExpect(status().isUnauthorized());
    }

    // Exercise 4
    @Test void aRetryReturnsTheSameTransfer() throws Exception {
        String first = send("ana", "k1", "a", "b", 100).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String second = send("ana", "k1", "a", "b", 100).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        assertEquals(first, second);
        assertEquals(900, balance("a"));
    }
    @Test void aReusedKeyIsRejected() throws Exception {
        send("ana", "k1", "a", "b", 100).andExpect(status().isCreated());
        send("ana", "k1", "a", "b", 999).andExpect(status().isUnprocessableContent());
        send("bo", "k1", "b", "a", 50).andExpect(status().isCreated()); // keys belong to one user
    }
    @Test void aFailedTransferDoesNotUseUpItsKey() throws Exception {
        send("ana", "k1", "a", "b", 5000).andExpect(status().isConflict());
        db.sql("update accounts set balance_cents = 9000 where id = 'a'").update();
        send("ana", "k1", "a", "b", 5000).andExpect(status().isCreated());
    }
    @Test void tenIdenticalRequestsAtOnceMoveMoneyOnce() throws Exception {
        Set<String> ids = ConcurrentHashMap.newKeySet();
        assertEquals(10, race(10, i -> ids.add(transfers.handle("ana", "same", new TransferCommand("a", "b", 100)))));
        assertEquals(1, ids.size());
        assertEquals(900, balance("a"));
    }

    // Exercise 5
    @Test void theRelayKeepsWhatItCouldNotPublish() {
        for (int i = 1; i <= 3; i++) ledger.transfer("t" + i, new TransferCommand("a", "b", 1));
        List<String> sent = new ArrayList<>();
        assertEquals(1, relay.publishPending((id, payload) -> {
            if (id.equals("t2")) throw new IllegalStateException("broker down");
            sent.add(id);
        }));
        assertEquals(2, relay.publishPending((id, payload) -> sent.add(id)));
        assertEquals(List.of("t1", "t2", "t3"), sent);
        assertEquals(0, relay.publishPending((id, payload) -> sent.add(id)));
    }
}
