package vn.huce.repository;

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
import vn.huce.repository.jpa.SchedulePatternJpaRepository;
import vn.huce.repository.jpa.ApprovalExecutionEntity;
import vn.huce.repository.jpa.ApprovalExecutionJpaRepository;
import vn.huce.repository.jpa.ApprovalRequestEntity;
import vn.huce.repository.jpa.ApprovalRequestJpaRepository;
import vn.huce.repository.jpa.ClassSessionEntity;
import vn.huce.repository.jpa.ClassSessionJpaRepository;
import vn.huce.repository.jpa.CourseSectionJpaRepository;
import vn.huce.repository.jpa.SemesterJpaRepository;
import vn.huce.repository.jpa.TimetableVersionJpaRepository;
import vn.huce.repository.jpa.WorkItemEntity;
import vn.huce.repository.jpa.WorkItemJpaRepository;

@Repository
public class ApprovalRepository {
    private final SqlStore store;
    private final SchedulePatternJpaRepository patterns;
    private final TimetableVersionJpaRepository versions;
    private final SemesterJpaRepository semesters;

    private final ApprovalRequestJpaRepository approvals;
    private final ApprovalExecutionJpaRepository executions;
    private final WorkItemJpaRepository workItems;
    private final ClassSessionJpaRepository sessions;
    private final CourseSectionJpaRepository sections;

    public ApprovalRepository(SqlStore store, TimetableVersionJpaRepository versions, SemesterJpaRepository semesters,
                              ApprovalRequestJpaRepository approvals, ApprovalExecutionJpaRepository executions,
                              WorkItemJpaRepository workItems, ClassSessionJpaRepository sessions,
                              CourseSectionJpaRepository sections, SchedulePatternJpaRepository patterns) {
        this.store = store;
        this.patterns = patterns;
        this.versions = versions;
        this.semesters = semesters;
        this.approvals = approvals;
        this.executions = executions;
        this.workItems = workItems;
        this.sessions = sessions;
        this.sections = sections;
    }

    public Map<String, Object> findApproval(long approvalId) {
        return store.need("""
                SELECT a.*,a.payload::text AS payload_json FROM approval_requests a
                JOIN timetable_versions t ON t.approval_request_id=a.id WHERE a.id=?
                """, approvalId);
    }

    public ApprovalRequestSnapshot findApprovalForMutation(long approvalId) {
        return approvals.findTimetableApproval(approvalId).orElseThrow(ApprovalRepository::notFound);
    }

    public int patternVersion(long patternId) {
        return patterns.findRevisionById(patternId).orElseThrow(ApprovalRepository::notFound).version();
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
        return workItems.saveAndFlush(new WorkItemEntity(actorId)).id();
    }

    public long createApproval(long workItemId, long actorId, String snapshotJson) {
        return approvals.saveAndFlush(new ApprovalRequestEntity(workItemId, actorId, snapshotJson)).id();
    }

    public void submitVersion(long versionId, long sectionCount, long approvalId) {
        versions.submit(versionId, Math.toIntExact(sectionCount), approvalId);
    }

    public void recordDecision(long approvalId, long actorId, String decision, String reason) {
        approvals.recordDecision(approvalId, actorId, ApprovalStatus.valueOf(decision), reason);
    }

    public void changeWorkStatus(long workItemId, String status) {
        workItems.changeStatus(workItemId, status);
    }

    public void returnVersion(long approvalId) {
        versions.returnForRevision(approvalId);
    }

    public String priorExecution(long approvalId) {
        return executions.findByApprovalRequestId(approvalId)
                .map(ApprovalExecutionJpaRepository.ExecutionResult::result).orElse(null);
    }

    public void insertSession(long sectionId, Long staffId, long roomId, int periodFrom, int periodCount,
                              LocalDateTime start, LocalDateTime end, long versionId, long patternId) {
        sessions.save(new ClassSessionEntity(sectionId, staffId, roomId, (short) periodFrom, (short) periodCount,
                start, end, versionId, patternId));
    }

    public void openSection(long sectionId) {
        sections.open(sectionId);
    }

    public void supersedePublished(long semesterId) {
        versions.supersedePublished(semesterId);
    }

    public void publishVersion(long versionId, long actorId) {
        versions.publish(versionId, actorId);
    }

    public void markApplied(long approvalId) {
        approvals.markApplied(approvalId);
    }

    public void saveExecution(long approvalId, String resultJson) {
        executions.save(new ApprovalExecutionEntity(approvalId, "fm05-publish:" + approvalId, resultJson));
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
