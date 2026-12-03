package vn.huce.repository.jpa;

import java.time.LocalDateTime;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import vn.huce.model.TimetableVersionStatus;

@Entity
@Table(name = "timetable_versions")
public class TimetableVersionEntity {
    @Id
    private Long id;
    private long semesterId;
    private int versionNo;

    @Enumerated(EnumType.STRING)
    private TimetableVersionStatus status;

    private int sectionCount;
    private Long approvalRequestId;
    private long createdBy;
    private Long publishedBy;
    private LocalDateTime publishedAt;

    protected TimetableVersionEntity() {
    }
}
