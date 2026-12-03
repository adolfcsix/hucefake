package vn.huce.repository.jpa;

import java.util.Optional;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.transaction.annotation.Transactional;
import vn.huce.model.ApprovalRequestSnapshot;
import vn.huce.model.ApprovalStatus;

public interface ApprovalRequestJpaRepository extends Repository<ApprovalRequestEntity, Long> {
    ApprovalRequestEntity saveAndFlush(ApprovalRequestEntity approval);

    @Query("""
            select new vn.huce.model.ApprovalRequestSnapshot(
                approval.id, approval.requestedBy, approval.workItemId, approval.status, approval.payload)
            from ApprovalRequestEntity approval
            join TimetableVersionEntity version on version.approvalRequestId = approval.id
            where approval.id = :id
            """)
    Optional<ApprovalRequestSnapshot> findTimetableApproval(long id);

    @Transactional
    @Modifying
    @Query("""
            update ApprovalRequestEntity set status = :status, decidedBy = :actorId,
                decidedAt = local datetime, decisionReason = :reason
            where id = :id
            """)
    void recordDecision(long id, long actorId, ApprovalStatus status, String reason);

    @Transactional
    @Modifying
    @Query("update ApprovalRequestEntity set status = APPLIED where id = :id")
    void markApplied(long id);
}
