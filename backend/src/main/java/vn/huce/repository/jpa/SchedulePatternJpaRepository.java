package vn.huce.repository.jpa;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.transaction.annotation.Transactional;
import vn.huce.model.SchedulePatternSnapshot;

public interface SchedulePatternJpaRepository extends Repository<SchedulePatternEntity, Long> {
    String SNAPSHOT = """
            select new vn.huce.model.SchedulePatternSnapshot(
                p.id, p.sectionId, p.staffId, p.roomId, p.dayOfWeek, p.periodFrom, p.periodCount,
                p.effectiveFrom, p.effectiveTo, p.source, p.runId, p.createdBy, p.createdAt, p.version,
            """;

    record Revision(int version) {
    }

    SchedulePatternEntity saveAndFlush(SchedulePatternEntity pattern);

    SchedulePatternEntity save(SchedulePatternEntity pattern);

    Optional<Revision> findRevisionById(long id);

    @Query(SNAPSHOT + " cast(null as Long)) from SchedulePatternEntity p where p.id = :id")
    Optional<SchedulePatternSnapshot> findSnapshot(long id);

    @Query(SNAPSHOT + """
             room.campusId)
            from SchedulePatternEntity p join TeachingRoomEntity room on room.id = p.roomId
            where p.id = :id
            """)
    Optional<SchedulePatternSnapshot> findWithCampus(long id);

    @Query(SNAPSHOT + """
             cast(null as Long))
            from SchedulePatternEntity p join CourseSectionEntity section on section.id = p.sectionId
            where section.status = 'DRAFT' order by p.id
            """)
    List<SchedulePatternSnapshot> findDraftPatterns();

    @Transactional
    @Modifying
    @Query("""
            update SchedulePatternEntity
            set roomId = :roomId, dayOfWeek = :day, periodFrom = :periodFrom, effectiveFrom = :fromDate,
                effectiveTo = :toDate, source = 'MANUAL', runId = null, version = version + 1
            where id = :id
            """)
    int updateManual(long id, long roomId, short day, short periodFrom, LocalDate fromDate, LocalDate toDate);

    @Transactional
    @Modifying
    @Query("delete from SchedulePatternEntity where id = :id")
    void deletePattern(long id);

    @Transactional
    @Modifying
    @Query("delete from SchedulePatternEntity where sectionId = :sectionId")
    void deleteForSection(long sectionId);

    @Transactional
    @Modifying
    @Query("update SchedulePatternEntity set staffId = :staffId, version = version + 1 where sectionId = :sectionId")
    void replaceLecturer(long sectionId, long staffId);
}
