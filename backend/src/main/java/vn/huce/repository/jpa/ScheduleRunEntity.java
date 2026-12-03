package vn.huce.repository.jpa;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import vn.huce.model.ScheduleRunStatus;

@Entity
@Table(name = "schedule_runs")
public class ScheduleRunEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private long semesterId;
    private long requestedBy;

    @JdbcTypeCode(SqlTypes.JSON)
    private String parameters;

    @Enumerated(EnumType.STRING)
    private ScheduleRunStatus status = ScheduleRunStatus.QUEUED;

    private int generationsRun;
    private Integer hardViolations;
    private BigDecimal softPenalty;
    private Double fitness;
    private String message;
    private LocalDateTime startedAt;
    private LocalDateTime finishedAt;

    protected ScheduleRunEntity() {
    }

    public ScheduleRunEntity(long semesterId, long requestedBy, String parameters) {
        this.semesterId = semesterId;
        this.requestedBy = requestedBy;
        this.parameters = parameters;
    }

    public long id() {
        return id;
    }
}
