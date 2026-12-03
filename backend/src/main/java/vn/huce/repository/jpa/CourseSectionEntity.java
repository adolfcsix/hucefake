package vn.huce.repository.jpa;

import java.time.LocalDate;
import java.time.LocalDateTime;
import vn.huce.model.SectionDraft;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "course_sections")
public class CourseSectionEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private long semesterId;
    private long subjectId;
    private String code;
    private int capacity;
    private short sessionsPerWeek;
    private short periodsPerSession;
    private String requiredRoomType;
    private LocalDate startDate;
    private LocalDate endDate;
    private long createdBy;

    @Column(insertable = false)
    private String status;

    @Column(insertable = false)
    private int version;

    @Column(insertable = false)
    private LocalDateTime updatedAt;

    protected CourseSectionEntity() {
    }

    public CourseSectionEntity(SectionDraft draft, long creatorId) {
        semesterId = draft.semesterId();
        subjectId = draft.subjectId();
        code = draft.code();
        capacity = Math.toIntExact(draft.capacity());
        sessionsPerWeek = (short) draft.sessionsPerWeek();
        periodsPerSession = (short) draft.periodsPerSession();
        requiredRoomType = draft.requiredRoomType();
        startDate = draft.startDate();
        endDate = draft.endDate();
        createdBy = creatorId;
    }

    public long id() {
        return id;
    }
}
