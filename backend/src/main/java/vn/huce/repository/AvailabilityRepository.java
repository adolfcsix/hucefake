package vn.huce.repository;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import vn.huce.model.AvailabilityEntry;
import vn.huce.repository.jpa.StaffAvailabilityEntity;
import vn.huce.repository.jpa.StaffAvailabilityJpaRepository;
import vn.huce.repository.jpa.StaffAvailabilityJpaRepository.Availability;

import static vn.huce.repository.SessionQueries.STAFF_IDS;

@Repository
public class AvailabilityRepository {
    private final SqlStore store;

    private final StaffAvailabilityJpaRepository availability;

    public AvailabilityRepository(SqlStore store, StaffAvailabilityJpaRepository availability) {
        this.store = store;
        this.availability = availability;
    }

    public List<Map<String, Object>> find(long staffId, long semesterId) {
        return availability.findAllByStaffIdAndSemesterIdOrderByDayOfWeekAscPeriodFromAscIdAsc(staffId, semesterId)
                .stream().map(AvailabilityRepository::responseRow).toList();
    }

    private static Map<String, Object> responseRow(Availability entry) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", entry.id());
        row.put("staff_id", entry.staffId());
        row.put("semester_id", entry.semesterId());
        row.put("day_of_week", (int) entry.dayOfWeek());
        row.put("period_from", (int) entry.periodFrom());
        row.put("period_to", (int) entry.periodTo());
        row.put("kind", entry.kind());
        row.put("reason", entry.reason());
        return row;
    }

    @Transactional
    public void replace(long staffId, long semesterId, List<AvailabilityEntry> entries) {
        availability.deleteForSemester(staffId, semesterId);
        availability.saveAllAndFlush(entries.stream()
                .map(entry -> new StaffAvailabilityEntity(staffId, semesterId, entry))
                .toList());
    }

    public List<Map<String, Object>> findConflictingSessions(long staffId, long semesterId) {
        return store.rows("""
                SELECT DISTINCT x.id,c.code AS section_code,to_char(x.start_at,'YYYY-MM-DD HH24:MI') AS start_at
                FROM class_sessions x JOIN course_sections c ON c.id=x.section_id
                JOIN staff_availability a ON a.staff_id=? AND a.semester_id=c.semester_id AND a.kind='BUSY'
                    AND a.day_of_week=EXTRACT(ISODOW FROM x.start_at)
                    AND a.period_from<=x.period_from+x.period_count-1 AND a.period_to>=x.period_from
                WHERE ?=ANY(
                """ + STAFF_IDS + ") AND c.semester_id=? AND x.status='PLANNED' AND x.start_at>=CURRENT_DATE",
                staffId, staffId, semesterId);
    }
}
