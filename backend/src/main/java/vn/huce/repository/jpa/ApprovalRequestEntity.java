package vn.huce.repository.jpa;

import java.time.LocalDateTime;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import vn.huce.model.ApprovalStatus;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "approval_requests")
public class ApprovalRequestEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private long workItemId;
    private long requestedBy;

    @JdbcTypeCode(SqlTypes.JSON)
    private String payload;

    @Enumerated(EnumType.STRING)
    private ApprovalStatus status = ApprovalStatus.PENDING;

    private Long decidedBy;
    private LocalDateTime decidedAt;
    private String decisionReason;

    protected ApprovalRequestEntity() {
    }

    public ApprovalRequestEntity(long workItemId, long requestedBy, String payload) {
        this.workItemId = workItemId;
        this.requestedBy = requestedBy;
        this.payload = payload;
    }

    public long id() {
        return id;
    }
}
