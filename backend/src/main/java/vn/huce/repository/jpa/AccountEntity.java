package vn.huce.repository.jpa;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "users")
public class AccountEntity {
    @Id
    Long id;
    String username;
    String passwordHash;
    String status;
    Long roleId;

    protected AccountEntity() {
    }
}
