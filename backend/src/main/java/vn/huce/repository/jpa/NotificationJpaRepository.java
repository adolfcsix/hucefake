package vn.huce.repository.jpa;

import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.transaction.annotation.Transactional;
import vn.huce.model.UnreadNotificationSummary;

public interface NotificationJpaRepository extends Repository<NotificationEntity, Long> {
    record Notice(long id, long userId, String message, LocalDateTime createdAt, LocalDateTime readAt) {
    }

    NotificationEntity saveAndFlush(NotificationEntity notification);

    List<Notice> findTop100ByUserIdOrderByIdDesc(long userId);

    Page<Notice> findByUserIdOrderByIdDesc(long userId, Pageable page);

    @Query("""
            select new vn.huce.model.UnreadNotificationSummary(count(notice), max(notice.id))
            from NotificationEntity notice
            where notice.userId = :userId and notice.readAt is null
            """)
    UnreadNotificationSummary unreadSummary(long userId);

    @Transactional
    @Modifying
    @Query("""
            update NotificationEntity notice set notice.readAt = local datetime
            where notice.userId = :userId and notice.readAt is null
            """)
    int markAll(long userId);

    @Transactional
    @Modifying
    @Query("""
            update NotificationEntity notice set notice.readAt = local datetime
            where notice.userId = :userId and notice.id = :notificationId and notice.readAt is null
            """)
    void markRead(long userId, long notificationId);

    @Transactional
    @Modifying
    @Query("""
            update NotificationEntity notice set notice.readAt = local datetime
            where notice.userId = :userId and notice.readAt is null and notice.id <= :lastId
            """)
    int markThrough(long userId, long lastId);
}
