package vn.huce.repository.jpa;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "roles")
public class RoleEntity {
    @Id
    Long roleId;
    String code;

    protected RoleEntity() {
    }
}
