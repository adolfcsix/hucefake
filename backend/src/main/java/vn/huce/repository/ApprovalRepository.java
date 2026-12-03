package vn.huce.repository;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Repository;
import vn.huce.exception.ApiFailure;
import vn.huce.model.ApprovalRequestSnapshot;
import vn.huce.model.ApprovalStatus;
import vn.huce.model.TimetableVersionSnapshot;
import vn.huce.model.TimetableVersionStatus;
import vn.huce.repository.jpa.SemesterJpaRepository;
import vn.huce.repository.jpa.TimetableVersionJpaRepository;

@Repository
public class ApprovalRepository {
    private final SqlStore store;
    private final TimetableVersionJpaRepository versions;
    private final SemesterJpaRepository semesters;

    public ApprovalRepository(SqlStore store, TimetableVersionJpaRepository versions, SemesterJpaRepository semesters) {
        this.store = store;
        this.versions = versions;
        this.semesters = semesters;
    }

    public Map<String, Object> findApproval(long approvalId) {
        return store.need("""
                SELECT a.*,a.payload::text AS payload_json FROM approval_requests a
                JOIN timetable_versions t ON t.approval_request_id=a.id WHERE a.id=?
                """, approvalId);
    }

    public ApprovalRequestSnapshot findApprovalForMutation(long approvalId) {
        return require(store.jdbc().query("""
                SELECT a.id,a.requested_by,a.work_item_id,a.status,a.payload::text AS payload_json
                FROM approval_requests a JOIN timetable_versions t ON t.approval_request_id=a.id
                WHERE a.id=?
                """, (rs, row) -> new ApprovalRequestSnapshot(rs.getLong("id"),
                rs.getLong("requested_by"), rs.getLong("work_item_id"),
                ApprovalStatus.valueOf(rs.getString("status")), rs.getString("payload_json")), approvalId));
    }

    public int patternVersion(long patternId) {
        return require(store.jdbc().query("SELECT version FROM section_schedule_patterns WHERE id=?",
                (rs, row) -> rs.getInt("version"), patternId));
    }

    public void requireSemester(long semesterId) {
        if (!semesters.existsById(semesterId)) {
            throw notFound();
        }
    }

    public boolean hasSubmittedVersion(long semesterId) {
        return versions.existsBySemesterIdAndStatus(semesterId, TimetableVersionStatus.SUBMITTED);
    }

    public Long findDraft(long semesterId, long actorId) {
        return versions.findFirstBySemesterIdAndCreatedByAndStatusOrderByIdDesc(
                semesterId, actorId, TimetableVersionStatus.DRAFT).map(TimetableVersionJpaRepository.VersionId::id)
                .orElse(null);
    }

    public long createDraft(long semesterId, long actorId) {
        List<Long> rows = store.jdbc().query("""
                INSERT INTO timetable_versions(semester_id,version_no,created_by)
                SELECT ?,COALESCE(max(version_no),0)+1,? FROM timetable_versions WHERE semester_id=? RETURNING id
                """, (rs, row) -> rs.getLong("id"), semesterId, actorId, semesterId);
        return require(rows);
    }

    public TimetableVersionSnapshot findVersion(long versionId) {
        return versions.findVersionById(versionId).orElseThrow(ApprovalRepository::notFound);
    }

    public TimetableVersionSnapshot findVersionForApproval(long approvalId) {
        return versions.findVersionByApprovalRequestId(approvalId).orElseThrow(ApprovalRepository::notFound);
    }

    private static <T> T require(List<T> rows) {
        if (rows.isEmpty()) {
            throw notFound();
        }
        return rows.getFirst();
    }

    private static ApiFailure notFound() {
        return new ApiFailure(404, "NOT_FOUND", "Không tìm thấy dữ liệu.");
    }

    public long createWorkItem(long actorId) {
        return require(store.jdbc().query(
                "INSERT INTO work_items(kind,created_by) VALUES ('TIMETABLE',?) RETURNING id",
                (rs, row) -> rs.getLong("id"), actorId));
    }

    public long createApproval(long workItemId, long actorId, String snapshotJson) {
        return require(store.jdbc().query("""
                INSERT INTO approval_requests(work_item_id,requested_by,payload) VALUES (?,?,?::jsonb) RETURNING id
                """, (rs, row) -> rs.getLong("id"), workItemId, actorId, snapshotJson));
    }

    public void submitVersion(long versionId, long sectionCount, long approvalId) {
        versions.submit(versionId, Math.toIntExact(sectionCount), approvalId);
    }

    public void recordDecision(long approvalId, long actorId, String decision, String reason) {
        store.jdbc().update("""
                UPDATE approval_requests SET status=?,decided_by=?,decided_at=now(),decision_reason=? WHERE id=?
                """, decision, actorId, reason, approvalId);
    }

    public void changeWorkStatus(long workItemId, String status) {
        store.jdbc().update("UPDATE work_items SET status=? WHERE id=?", status, workItemId);
    }

    public void returnVersion(long approvalId) {
        versions.returnForRevision(approvalId);
    }

    public String priorExecution(long approvalId) {
        List<String> rows = store.jdbc().query(
                "SELECT result::text AS result FROM execution_records WHERE approval_request_id=?",
                (rs, row) -> rs.getString("result"), approvalId);
        return rows.isEmpty() ? null : rows.getFirst();
    }

    public void insertSession(long sectionId, Long staffId, long roomId, int periodFrom, int periodCount,
                              LocalDateTime start, LocalDateTime end, long versionId, long patternId) {
        store.jdbc().update("""
                INSERT INTO class_sessions(section_id,staff_id,room_id,period_from,period_count,
                    start_at,end_at,timetable_version_id,pattern_id)
                VALUES (?,?,?,?,?,?,?,?,?)
                """, sectionId, staffId, roomId, periodFrom, periodCount,
                Timestamp.valueOf(start), Timestamp.valueOf(end), versionId, patternId);
    }

    public void openSection(long sectionId) {
        store.jdbc().update("""
                UPDATE course_sections SET status='OPEN',version=version+1,updated_at=now() WHERE id=?
                """, sectionId);
    }

    public void supersedePublished(long semesterId) {
        versions.supersedePublished(semesterId);
    }

    public void publishVersion(long versionId, long actorId) {
        versions.publish(versionId, actorId);
    }

    public void markApplied(long approvalId) {
        store.jdbc().update("UPDATE approval_requests SET status='APPLIED' WHERE id=?", approvalId);
    }

    public void saveExecution(long approvalId, String resultJson) {
        store.jdbc().update("""
                INSERT INTO execution_records(approval_request_id,idempotency_key,result) VALUES (?,?,?::jsonb)
                """, approvalId, "fm05-publish:" + approvalId, resultJson);
    }

    public Object findVersions(Map<String, String> query, long semesterId, String status) {
        return store.paged(query, """
                SELECT t.*,a.status AS decision_status,a.decision_reason,u.username AS created_by_name
                FROM timetable_versions t JOIN users u ON u.id=t.created_by
                LEFT JOIN approval_requests a ON a.id=t.approval_request_id
                WHERE t.semester_id=? AND (?::text IS NULL OR t.status=?)
                """, Arrays.asList(semesterId, status, status), "version_no DESC,id DESC");
    }
}
