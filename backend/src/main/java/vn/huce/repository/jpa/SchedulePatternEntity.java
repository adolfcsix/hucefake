package vn.huce.repository.jpa;

import java.time.LocalDate;
import java.time.LocalDateTime;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import vn.huce.model.PatternDraft;

@Entity
@Table(name = "section_schedule_patterns")
public class SchedulePatternEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private long sectionId;
    private Long staffId;
    private long roomId;
    private short dayOfWeek;
    private short periodFrom;
    private short periodCount;
    private LocalDate effectiveFrom;
    private LocalDate effectiveTo;
    private String source;
    private Long runId;
    private long createdBy;

    @Column(insertable = false, updatable = false)
    private LocalDateTime createdAt;

    private int version;

    protected SchedulePatternEntity() {
    }

    public SchedulePatternEntity(PatternDraft draft, long actorId, Long runId) {
        sectionId = draft.sectionId();
        staffId = draft.staffId();
        roomId = draft.roomId();
        dayOfWeek = (short) draft.dayOfWeek();
        periodFrom = (short) draft.periodFrom();
        periodCount = (short) draft.periodCount();
        effectiveFrom = draft.effectiveFrom();
        effectiveTo = draft.effectiveTo();
        source = runId == null ? "MANUAL" : "GENETIC";
        this.runId = runId;
        createdBy = actorId;
    }

    public long id() {
        return id;
    }
}
