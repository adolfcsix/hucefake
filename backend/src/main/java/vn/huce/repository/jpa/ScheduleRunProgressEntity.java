package vn.huce.repository.jpa;

import java.math.BigDecimal;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

@Entity
@Table(name = "schedule_run_progress")
@IdClass(ScheduleRunProgressId.class)
public class ScheduleRunProgressEntity {
    @Id
    private long runId;

    @Id
    private int generation;

    private int hardViolations;
    private BigDecimal softPenalty;

    protected ScheduleRunProgressEntity() {
    }
}
