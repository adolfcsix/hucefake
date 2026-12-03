package vn.huce.repository.jpa;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "staff_profiles")
public class StaffProfileEntity {
    @Id
    Long id;
    Long userId;
    Long unitId;
    String status;

    protected StaffProfileEntity() {
    }
}
