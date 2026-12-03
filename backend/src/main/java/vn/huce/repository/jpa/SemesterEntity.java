package vn.huce.repository.jpa;

import java.time.LocalDate;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "semesters")
public class SemesterEntity {
    @Id
    Long id;
    Long yearId;
    String code;
    LocalDate startDate;
    LocalDate endDate;
    String status;

    protected SemesterEntity() {
    }
}
