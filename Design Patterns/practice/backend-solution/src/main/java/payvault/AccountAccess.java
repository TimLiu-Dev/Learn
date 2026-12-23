package payvault;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/**
 * Exercise 3 - Lesson 42: being logged in does not mean that you own this account.
 * Throw AccountNotFound for a foreign account too, so nobody can find out which IDs exist.
 */
@Component
public class AccountAccess {
    private final JdbcClient db;

    public AccountAccess(JdbcClient db) { this.db = db; }

    public void requireOwner(String user, String accountId) {
        boolean owns = db.sql("select count(*) from accounts where id = ? and owner = ?")
                .params(accountId, user).query(Long.class).single() == 1;
        if (!owns) throw new Errors.AccountNotFound();
    }
}
