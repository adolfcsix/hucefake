package vn.huce.repository.jpa;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "subjects")
public class SubjectEntity {
    @Id
    Long id;
    String code;
    String name;
    String status;
    Long managingUnitId;

    protected SubjectEntity() {
    }
}
