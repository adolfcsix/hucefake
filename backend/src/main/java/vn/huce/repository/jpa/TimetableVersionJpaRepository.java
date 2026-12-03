package vn.huce.repository.jpa;

import java.util.Optional;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.transaction.annotation.Transactional;
import vn.huce.model.TimetableVersionSnapshot;
import vn.huce.model.TimetableVersionStatus;

public interface TimetableVersionJpaRepository extends Repository<TimetableVersionEntity, Long> {
    record VersionId(long id) {
    }

    Optional<TimetableVersionSnapshot> findVersionById(long id);

    Optional<TimetableVersionSnapshot> findVersionByApprovalRequestId(long approvalRequestId);

    Optional<VersionId> findFirstBySemesterIdAndCreatedByAndStatusOrderByIdDesc(
            long semesterId, long createdBy, TimetableVersionStatus status);

    boolean existsBySemesterIdAndStatus(long semesterId, TimetableVersionStatus status);

    @Transactional
    @Modifying
    @Query("""
            update TimetableVersionEntity
            set status = SUBMITTED, sectionCount = :sectionCount, approvalRequestId = :approvalId
            where id = :versionId
            """)
    void submit(long versionId, int sectionCount, long approvalId);

    @Transactional
    @Modifying
    @Query("update TimetableVersionEntity set status = RETURNED where approvalRequestId = :approvalId")
    void returnForRevision(long approvalId);

    @Transactional
    @Modifying
    @Query("update TimetableVersionEntity set status = SUPERSEDED where semesterId = :semesterId and status = PUBLISHED")
    void supersedePublished(long semesterId);

    @Transactional
    @Modifying
    @Query("""
            update TimetableVersionEntity set status = PUBLISHED, publishedBy = :actorId, publishedAt = local datetime
            where id = :versionId
            """)
    void publish(long versionId, long actorId);
}
