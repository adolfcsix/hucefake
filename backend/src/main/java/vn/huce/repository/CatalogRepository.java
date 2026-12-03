package vn.huce.repository;

import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Repository;
import vn.huce.repository.jpa.SemesterJpaRepository;
import vn.huce.repository.jpa.SubjectJpaRepository;
import vn.huce.repository.jpa.NonTeachingDayJpaRepository;
import vn.huce.repository.jpa.TeachingPeriodJpaRepository;
import vn.huce.repository.jpa.TeachingRoomJpaRepository;

@Repository
public class CatalogRepository {
    private static final DateTimeFormatter HOUR_MINUTE = DateTimeFormatter.ofPattern("HH:mm");

    private final SqlStore store;

    private final SemesterJpaRepository semesters;
    private final SubjectJpaRepository subjects;

    private final TeachingRoomJpaRepository rooms;
    private final NonTeachingDayJpaRepository holidays;
    private final TeachingPeriodJpaRepository periods;

    public CatalogRepository(SqlStore store, SemesterJpaRepository semesters, SubjectJpaRepository subjects,
                             TeachingRoomJpaRepository rooms, NonTeachingDayJpaRepository holidays,
                             TeachingPeriodJpaRepository periods) {
        this.store = store;
        this.semesters = semesters;
        this.subjects = subjects;
        this.rooms = rooms;
        this.holidays = holidays;
        this.periods = periods;
    }

    public boolean ready() {
        return store.exists("SELECT 1 FROM fm05_runtime_mode WHERE singleton=true");
    }

    public List<Map<String, Object>> semesters() {
        return semesters.findAllByOrderByStartDateDescIdDesc().stream()
                .map(semester -> Map.<String, Object>of(
                        "id", semester.id(), "year_id", semester.yearId(), "code", semester.code(),
                        "start_date", semester.startDate().toString(), "end_date", semester.endDate().toString(),
                        "status", semester.status()))
                .toList();
    }

    public List<Map<String, Object>> campuses(boolean manager, Long staffId) {
        return store.rows("""
                SELECT c.* FROM campuses c WHERE c.status='ACTIVE'
                AND (? OR EXISTS(SELECT 1 FROM staff_campuses x WHERE x.campus_id=c.id AND x.staff_id=?))
                ORDER BY c.code
                """, manager, staffId);
    }

    public List<Map<String, Object>> rooms() {
        return rooms.findAllByOrderByCodeAsc().stream().map(room -> Map.<String, Object>of(
                "id", room.id(), "campus_id", room.campusId(), "code", room.code(), "name", room.name(),
                "capacity", room.capacity(), "type", room.type(), "status", room.status())).toList();
    }

    public List<Map<String, Object>> lecturers() {
        return store.rows("""
                SELECT s.id,s.code,u.username FROM staff_profiles s
                JOIN users u ON u.id=s.user_id JOIN roles r ON r.role_id=u.role_id
                WHERE s.status='ACTIVE' AND u.status='ACTIVE' AND r.code='LECTURER' ORDER BY s.code
                """);
    }

    public List<Map<String, Object>> groups() {
        return store.rows("SELECT id,code,capacity FROM academic_groups ORDER BY code");
    }

    public List<Map<String, Object>> subjects(boolean manager, Long unitId) {
        if (!manager && unitId == null) {
            return List.of();
        }
        var availableSubjects = manager
                ? subjects.findByStatusOrderByCode("ACTIVE")
                : subjects.findByStatusAndManagingUnitIdOrderByCode("ACTIVE", unitId);
        return availableSubjects.stream()
                .map(subject -> Map.<String, Object>of("id", subject.id(), "code", subject.code(), "name", subject.name()))
                .toList();
    }

    public List<Map<String, Object>> periods() {
        return periods.findAllByOrderByCampusIdAscPeriodNoAscEffectiveFromDesc().stream().map(period -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", period.id());
            row.put("campus_id", period.campusId());
            row.put("period_no", (int) period.periodNo());
            row.put("shift", period.shift());
            row.put("effective_from", period.effectiveFrom().toString());
            row.put("effective_to", period.effectiveTo() == null ? null : period.effectiveTo().toString());
            row.put("start_time", HOUR_MINUTE.format(period.startTime()));
            row.put("end_time", HOUR_MINUTE.format(period.endTime()));
            return row;
        }).toList();
    }

    public List<Map<String, Object>> holidays() {
        return holidays.findAllByOrderByStartDateDesc().stream().map(holiday -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", holiday.id());
            row.put("campus_id", holiday.campusId());
            row.put("start_date", holiday.startDate().toString());
            row.put("end_date", holiday.endDate().toString());
            row.put("name", holiday.name());
            row.put("created_by", holiday.createdBy());
            return row;
        }).toList();
    }
}
