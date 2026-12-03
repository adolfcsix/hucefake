package vn.huce.repository;

import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.data.domain.PageRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import vn.huce.model.UnreadNotificationSummary;
import vn.huce.repository.jpa.NotificationEntity;
import vn.huce.repository.jpa.NotificationJpaRepository;
import vn.huce.repository.jpa.NotificationJpaRepository.Notice;
import vn.huce.validation.Inputs;

@Repository
public class NotificationRepository {
    private final JdbcTemplate jdbc;
    private final NotificationJpaRepository notices;

    public NotificationRepository(JdbcTemplate jdbc, NotificationJpaRepository notices) {
        this.jdbc = jdbc;
        this.notices = notices;
    }

    public void notifyManagers(String message) {
        jdbc.update("""
                INSERT INTO notifications(user_id,message) SELECT u.id,? FROM users u
                JOIN roles r ON r.role_id=u.role_id WHERE u.status='ACTIVE' AND r.code='MANAGER'
                """, message);
    }

    public void notifyUser(long userId, String message) {
        notices.saveAndFlush(new NotificationEntity(userId, message));
    }

    public void notifySection(long sectionId, String message) {
        jdbc.update("""
                INSERT INTO notifications(user_id,message) SELECT recipient,? FROM (
                    SELECT p.user_id AS recipient FROM section_assignments a
                    JOIN staff_profiles p ON p.id=a.staff_id WHERE a.section_id=? AND a.valid_to IS NULL
                    UNION SELECT student_user_id FROM section_enrollments WHERE section_id=? AND status='ENROLLED'
                ) audience
                """, message, sectionId, sectionId);
    }

    public void notifyStaffProfile(long staffId, String message) {
        jdbc.update("INSERT INTO notifications(user_id,message) SELECT user_id,? FROM staff_profiles WHERE id=?",
                message, staffId);
    }

    public void notifyScopedStaff(Object unitId, Object roomId, String message) {
        jdbc.update("""
                INSERT INTO notifications(user_id,message)
                SELECT p.user_id,? FROM staff_profiles p JOIN users u ON u.id=p.user_id
                JOIN roles r ON r.role_id=u.role_id
                WHERE p.unit_id=? AND p.status='ACTIVE' AND u.status='ACTIVE' AND r.code='STAFF'
                AND (?::bigint IS NULL OR EXISTS(
                    SELECT 1 FROM teaching_rooms t JOIN staff_campuses sc ON sc.campus_id=t.campus_id
                    JOIN campuses c ON c.id=t.campus_id WHERE t.id=? AND sc.staff_id=p.id AND c.status='ACTIVE'))
                """, message, unitId, roomId, roomId);
    }

    public Object findForUser(long userId, Map<String, String> page) {
        if (!page.containsKey("page") && !page.containsKey("pageSize")) {
            return notices.findTop100ByUserIdOrderByIdDesc(userId).stream()
                    .map(NotificationRepository::responseRow).toList();
        }
        int number = (int) Inputs.number(page.getOrDefault("page", "1"), 1, 100000);
        int size = (int) Inputs.number(page.getOrDefault("pageSize", "25"), 1, 100);
        var result = notices.findByUserIdOrderByIdDesc(userId, PageRequest.of(number - 1, size));
        return Map.of("items", result.map(NotificationRepository::responseRow).getContent(),
                "total", result.getTotalElements(), "page", number, "pageSize", size);
    }

    private static Map<String, Object> responseRow(Notice notice) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", notice.id());
        row.put("user_id", notice.userId());
        row.put("message", notice.message());
        row.put("created_at", notice.createdAt().toString());
        row.put("read_at", notice.readAt() == null ? null : notice.readAt().toString());
        return row;
    }

    public int markAll(long userId) {
        return notices.markAll(userId);
    }

    public void markRead(long userId, long notificationId) {
        notices.markRead(userId, notificationId);
    }

    public UnreadNotificationSummary unreadSummary(long userId) {
        return notices.unreadSummary(userId);
    }

    public int markThrough(long userId, long lastId) {
        return notices.markThrough(userId, lastId);
    }
}
