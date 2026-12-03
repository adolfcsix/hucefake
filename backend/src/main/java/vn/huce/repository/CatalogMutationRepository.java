package vn.huce.repository;

import java.sql.Date;
import java.sql.Time;
import vn.huce.exception.ApiFailure;
import vn.huce.model.PeriodRevision;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Repository;
import vn.huce.model.HolidayDraft;
import vn.huce.model.PeriodDraft;
import vn.huce.model.RoomDraft;
import vn.huce.repository.jpa.NonTeachingDayEntity;
import vn.huce.repository.jpa.NonTeachingDayJpaRepository;
import vn.huce.repository.jpa.TeachingPeriodEntity;
import vn.huce.repository.jpa.TeachingPeriodJpaRepository;
import vn.huce.repository.jpa.TeachingRoomEntity;
import vn.huce.repository.jpa.TeachingRoomJpaRepository;

@Repository
public class CatalogMutationRepository {
    private final SqlStore store;

    private final TeachingRoomJpaRepository rooms;
    private final NonTeachingDayJpaRepository holidays;
    private final TeachingPeriodJpaRepository periods;

    public CatalogMutationRepository(SqlStore store, TeachingRoomJpaRepository rooms,
                                     NonTeachingDayJpaRepository holidays, TeachingPeriodJpaRepository periods) {
        this.store = store;
        this.rooms = rooms;
        this.holidays = holidays;
        this.periods = periods;
    }

    private static ApiFailure notFound() {
        return new ApiFailure(404, "NOT_FOUND", "Không tìm thấy dữ liệu.");
    }

    public long roomCampus(long roomId) {
        return rooms.findRoomById(roomId).orElseThrow(CatalogMutationRepository::notFound).campusId();
    }

    public long insertRoom(RoomDraft draft) {
        return rooms.saveAndFlush(new TeachingRoomEntity(draft)).id();
    }

    public long updateRoom(long roomId, RoomDraft draft) {
        int updated = rooms.updateDetails(roomId, draft.code(), draft.name(), Math.toIntExact(draft.capacity()),
                draft.type(), draft.status());
        if (updated == 0) {
            throw notFound();
        }
        return roomId;
    }

    public List<Map<String, Object>> affectedRoomSessions(long roomId, RoomDraft draft) {
        return store.rows("""
                SELECT x.id,c.code AS section_code,to_char(x.start_at,'YYYY-MM-DD HH24:MI') AS start_at
                FROM class_sessions x JOIN course_sections c ON c.id=x.section_id
                WHERE x.room_id=? AND x.status='PLANNED' AND x.start_at>=CURRENT_DATE
                AND (?<>'ACTIVE' OR c.capacity>? OR c.required_room_type<>?)
                """, roomId, draft.status(), draft.capacity(), draft.type());
    }

    public List<Map<String, Object>> affectedRoomPatterns(long roomId, RoomDraft draft) {
        return store.rows("""
                SELECT p.id,c.code AS section_code FROM section_schedule_patterns p
                JOIN course_sections c ON c.id=p.section_id
                WHERE p.room_id=? AND c.status='DRAFT' AND (?<>'ACTIVE' OR c.capacity>? OR c.required_room_type<>?)
                """, roomId, draft.status(), draft.capacity(), draft.type());
    }

    public long activeCampusCount() {
        return store.jdbc().queryForObject("SELECT count(*) FROM campuses WHERE status='ACTIVE'", Long.class);
    }

    public Long holidayCampus(long holidayId) {
        return holidays.findHolidayById(holidayId).orElseThrow(CatalogMutationRepository::notFound).campusId();
    }

    public List<Map<String, Object>> affectedHolidaySessions(HolidayDraft draft) {
        return store.rows("""
                SELECT x.id,c.code AS section_code,to_char(x.start_at,'YYYY-MM-DD HH24:MI') AS start_at
                FROM class_sessions x JOIN course_sections c ON c.id=x.section_id
                LEFT JOIN teaching_rooms r ON r.id=x.room_id
                WHERE (?::bigint IS NULL OR r.campus_id=?) AND x.status='PLANNED'
                AND x.start_at>=?::date AND x.start_at<?::date+1
                """, draft.campusId(), draft.campusId(), Date.valueOf(draft.startDate()), Date.valueOf(draft.endDate()));
    }

    public long insertHoliday(HolidayDraft draft, long actorId) {
        return holidays.saveAndFlush(new NonTeachingDayEntity(draft, actorId)).id();
    }

    public long updateHoliday(long holidayId, HolidayDraft draft) {
        int updated = holidays.updateDetails(holidayId, draft.campusId(), draft.startDate(), draft.endDate(), draft.name());
        if (updated == 0) {
            throw notFound();
        }
        return holidayId;
    }

    public PeriodRevision latestPeriod(PeriodDraft draft) {
        return periods.findFirstByCampusIdAndPeriodNoOrderByEffectiveFromDesc(draft.campusId(), (short) draft.periodNumber())
                .orElse(null);
    }

    public List<Map<String, Object>> affectedPeriodSessions(PeriodDraft draft) {
        return store.rows("""
                SELECT x.id,c.code AS section_code FROM class_sessions x
                JOIN teaching_rooms t ON t.id=x.room_id JOIN course_sections c ON c.id=x.section_id
                WHERE t.campus_id=? AND x.status='PLANNED' AND x.start_at>=?::date
                AND ? BETWEEN x.period_from AND x.period_from+x.period_count-1
                """, draft.campusId(), Date.valueOf(draft.effectiveFrom()), draft.periodNumber());
    }

    public boolean overlapsOtherPeriods(PeriodDraft draft) {
        return store.exists("""
                SELECT 1 FROM period_definitions WHERE campus_id=? AND period_no<>? AND status='ACTIVE'
                AND (effective_to IS NULL OR effective_to>=?::date)
                AND ((period_no<? AND end_time>?::time) OR (period_no>? AND start_time<?::time))
                """, draft.campusId(), draft.periodNumber(), Date.valueOf(draft.effectiveFrom()),
                draft.periodNumber(), Time.valueOf(draft.startTime()), draft.periodNumber(), Time.valueOf(draft.endTime()));
    }

    public void closePeriod(long periodId, PeriodDraft replacement) {
        periods.close(periodId, replacement.effectiveFrom().minusDays(1));
    }

    public long insertPeriod(PeriodDraft draft) {
        return periods.saveAndFlush(new TeachingPeriodEntity(draft)).id();
    }
}
