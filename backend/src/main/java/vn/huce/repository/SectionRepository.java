package vn.huce.repository;

import java.sql.Date;
import java.time.LocalDate;
import java.util.Locale;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import vn.huce.exception.ApiFailure;
import vn.huce.model.AssignmentRole;
import vn.huce.model.SectionDraft;
import vn.huce.model.SectionEditSnapshot;
import vn.huce.model.SessionSectionSnapshot;
import vn.huce.model.SectionSemester;
import vn.huce.model.SectionSubject;
import vn.huce.model.TimetableVersionStatus;
import vn.huce.repository.jpa.SchedulePatternJpaRepository;
import vn.huce.repository.jpa.CourseSectionEntity;
import vn.huce.repository.jpa.CourseSectionJpaRepository;
import vn.huce.repository.jpa.SemesterJpaRepository;
import vn.huce.repository.jpa.SubjectJpaRepository;
import vn.huce.repository.jpa.TimetableVersionJpaRepository;

import static vn.huce.repository.SectionQueries.PATTERN_SQL;
import static vn.huce.repository.SectionQueries.SECTION_SQL;

@Repository
public class SectionRepository {
    private final SqlStore store;
    private final SchedulePatternJpaRepository patterns;
    private final CourseSectionJpaRepository sections;
    private final SemesterJpaRepository semesters;
    private final SubjectJpaRepository subjects;
    private final TimetableVersionJpaRepository timetableVersions;

    public SectionRepository(SqlStore store, CourseSectionJpaRepository sections,
                             SemesterJpaRepository semesters, SubjectJpaRepository subjects,
                             TimetableVersionJpaRepository timetableVersions, SchedulePatternJpaRepository patterns) {
        this.store = store;
        this.patterns = patterns;
        this.sections = sections;
        this.semesters = semesters;
        this.subjects = subjects;
        this.timetableVersions = timetableVersions;
    }

    public Object findSections(Map<String, String> page, long semesterId, Long unitId,
                               String status, Long subjectId, String search) {
        return store.paged(page, SECTION_SQL + """
                WHERE c.semester_id=? AND (?::bigint IS NULL OR s.managing_unit_id=?)
                AND (?::text IS NULL OR c.status=?) AND (?::bigint IS NULL OR c.subject_id=?)
                AND (c.code ILIKE ? OR s.name ILIKE ?)
                """, Arrays.asList(semesterId, unitId, unitId, status, status,
                subjectId, subjectId, search, search), "code,id");
    }

    public Object findPatterns(Map<String, String> page, long semesterId) {
        return store.paged(page, PATTERN_SQL + " WHERE c.semester_id=?",
                List.of(semesterId), "day_of_week,period_from,id");
    }

    public boolean hasSubmittedTimetable(long semesterId) {
        return timetableVersions.existsBySemesterIdAndStatus(semesterId, TimetableVersionStatus.SUBMITTED);
    }

    public Map<String, Object> findSection(long sectionId) {
        return store.need(SECTION_SQL + " WHERE c.id=?", sectionId);
    }

    public SessionSectionSnapshot findSectionForSession(long sectionId) {
        return require(store.jdbc().query("""
                SELECT c.id,c.semester_id,c.code,c.status,c.capacity,c.required_room_type,s.managing_unit_id
                FROM course_sections c JOIN subjects s ON s.id=c.subject_id WHERE c.id=?
                """, (rs, row) -> new SessionSectionSnapshot(rs.getLong("id"), rs.getLong("semester_id"),
                rs.getString("code"), rs.getString("status"), rs.getInt("capacity"),
                rs.getString("required_room_type"), rs.getObject("managing_unit_id", Long.class)), sectionId));
    }

    public SectionEditSnapshot findSectionForEdit(long sectionId) {
        Map<String, Object> row = findSection(sectionId);
        return new SectionEditSnapshot(sectionId, ((Number) row.get("semester_id")).longValue(),
                row.get("managing_unit_id") == null ? null : ((Number) row.get("managing_unit_id")).longValue(),
                (String) row.get("status"), ((Number) row.get("version")).longValue(),
                ((Number) row.get("scheduled")).longValue(), ((Number) row.get("sessions_per_week")).intValue(),
                ((Number) row.get("periods_per_session")).intValue(),
                row.get("staff_id") == null ? null : ((Number) row.get("staff_id")).longValue(),
                LocalDate.parse((String) row.get("start_date")), LocalDate.parse((String) row.get("end_date")), row);
    }

    public SectionSemester findSemester(long semesterId) {
        return semesters.findSemesterById(semesterId)
                .map(semester -> new SectionSemester(
                        semester.id(), semester.code(), semester.status(), semester.startDate(), semester.endDate()))
                .orElseThrow(SectionRepository::notFound);
    }

    public SectionSubject findSubject(long subjectId) {
        return subjects.findSubjectById(subjectId).orElseThrow(SectionRepository::notFound);
    }

    private static ApiFailure notFound() {
        return new ApiFailure(404, "NOT_FOUND", "Không tìm thấy dữ liệu.");
    }

    private static <T> T require(List<T> rows) {
        if (rows.isEmpty()) {
            throw notFound();
        }
        return rows.getFirst();
    }

    public boolean codeExists(long semesterId, String code) {
        return sections.existsBySemesterIdAndCode(semesterId, code);
    }

    public long insertDraft(SectionDraft draft, long creatorId) {
        return sections.saveAndFlush(new CourseSectionEntity(draft, creatorId)).id();
    }

    public SectionSubject findActiveSubjectByCode(Long unitId, String code) {
        if (unitId == null) {
            return null;
        }
        List<SectionSubject> matches = subjects.findByManagingUnitIdAndStatusAndCodeIn(
                unitId, "ACTIVE", List.of(code, code.toUpperCase(Locale.ROOT)));
        return matches.stream().filter(subject -> subject.code().equals(code)).findFirst()
                .orElseGet(() -> matches.isEmpty() ? null : matches.getFirst());
    }

    public boolean hasIncompatiblePatterns(long sectionId, SectionDraft draft) {
        return store.exists("""
                SELECT 1 FROM section_schedule_patterns p JOIN teaching_rooms r ON r.id=p.room_id
                WHERE p.section_id=? AND (p.period_count<>? OR p.effective_from<?
                    OR p.effective_to>? OR r.capacity<? OR r.type<>?)
                """, sectionId, draft.periodsPerSession(), Date.valueOf(draft.startDate()),
                Date.valueOf(draft.endDate()), draft.capacity(), draft.requiredRoomType());
    }

    public void updateDraft(long sectionId, SectionDraft draft) {
        sections.updateDraft(sectionId, draft.subjectId(), draft.code(), Math.toIntExact(draft.capacity()),
                (short) draft.sessionsPerWeek(), (short) draft.periodsPerSession(), draft.requiredRoomType(),
                draft.startDate(), draft.endDate());
    }

    @Transactional
    public void cancelDraft(long sectionId) {
        patterns.deleteForSection(sectionId);
        sections.cancelDraft(sectionId);
    }

    public boolean isActiveLecturer(long staffId) {
        return store.exists("""
                SELECT 1 FROM staff_profiles p JOIN users u ON u.id=p.user_id JOIN roles r ON r.role_id=u.role_id
                WHERE p.id=? AND p.status='ACTIVE' AND u.status='ACTIVE' AND r.code='LECTURER'
                """, staffId);
    }

    public record Assignment(long id, long staffId, AssignmentRole role) {
    }

    public List<Assignment> activeAssignments(long sectionId) {
        return store.jdbc().query("""
                SELECT id,staff_id,role FROM section_assignments WHERE section_id=? AND valid_to IS NULL
                """, (rs, row) -> new Assignment(rs.getLong("id"), rs.getLong("staff_id"),
                        AssignmentRole.valueOf(rs.getString("role"))),
                sectionId);
    }

    public void closeAssignment(long assignmentId) {
        store.jdbc().update("""
                UPDATE section_assignments SET valid_to=GREATEST(valid_from,CURRENT_DATE) WHERE id=?
                """, assignmentId);
    }

    public void addAssignment(long sectionId, long staffId, AssignmentRole role, LocalDate validFrom, long actorId) {
        store.jdbc().update("""
                INSERT INTO section_assignments(section_id,staff_id,role,valid_from,assigned_by) VALUES (?,?,?,?,?)
                """, sectionId, staffId, role.name(), Date.valueOf(validFrom), actorId);
    }

    public void replacePatternLecturer(long sectionId, long staffId) {
        patterns.replaceLecturer(sectionId, staffId);
    }

    public void touch(long sectionId) {
        sections.touch(sectionId);
    }

    public void replaceTargetGroups(long sectionId, Iterable<Long> groupIds) {
        store.jdbc().update("DELETE FROM section_target_groups WHERE section_id=?", sectionId);
        for (long groupId : groupIds) {
            store.jdbc().update("INSERT INTO section_target_groups(section_id,group_id) VALUES (?,?)",
                    sectionId, groupId);
        }
    }
}
