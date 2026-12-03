package vn.huce.repository.jpa;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "schedule_run_items")
public class ScheduleRunItemEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private long runId;
    private long sectionId;
    private Long staffId;
    private long roomId;
    private short dayOfWeek;
    private short periodFrom;
    private short periodCount;
    private String violationNote;

    protected ScheduleRunItemEntity() {
    }

    public ScheduleRunItemEntity(long runId, long sectionId, Long staffId, long roomId,
                                 short dayOfWeek, short periodFrom, short periodCount, String violationNote) {
        this.runId = runId;
        this.sectionId = sectionId;
        this.staffId = staffId;
        this.roomId = roomId;
        this.dayOfWeek = dayOfWeek;
        this.periodFrom = periodFrom;
        this.periodCount = periodCount;
        this.violationNote = violationNote;
    }
}
