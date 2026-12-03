package vn.huce.repository.jpa;

import java.time.LocalDateTime;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "class_sessions")
public class ClassSessionEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private long sectionId;
    private Long staffId;
    private long roomId;
    private short periodFrom;
    private short periodCount;
    private LocalDateTime startAt;
    private LocalDateTime endAt;
    private long timetableVersionId;
    private long patternId;

    protected ClassSessionEntity() {
    }

    public ClassSessionEntity(long sectionId, Long staffId, long roomId, short periodFrom, short periodCount,
                              LocalDateTime startAt, LocalDateTime endAt, long timetableVersionId, long patternId) {
        this.sectionId = sectionId;
        this.staffId = staffId;
        this.roomId = roomId;
        this.periodFrom = periodFrom;
        this.periodCount = periodCount;
        this.startAt = startAt;
        this.endAt = endAt;
        this.timetableVersionId = timetableVersionId;
        this.patternId = patternId;
    }
}
