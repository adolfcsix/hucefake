package vn.huce.repository;

import java.util.Optional;
import org.springframework.stereotype.Repository;
import vn.huce.Accounts.Actor;
import vn.huce.repository.jpa.AccountJpaRepository;

@Repository
public class AccountRepository {
    private final AccountJpaRepository accounts;

    public AccountRepository(AccountJpaRepository accounts) {
        this.accounts = accounts;
    }

    public record AccountRecord(Actor actor, String passwordHash, String status) {
    }

    public Optional<AccountRecord> findByUsername(String username) {
        return accounts.findByUsername(username).map(account -> new AccountRecord(
                new Actor(account.getId(), account.getUsername(), account.getRole(), account.getStaffId(), account.getUnitId()),
                account.getPasswordHash(), account.getStatus()));
    }
}
