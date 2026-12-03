package vn.huce.repository.jpa;

import java.time.LocalDate;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.transaction.annotation.Transactional;

public interface CourseSectionJpaRepository extends Repository<CourseSectionEntity, Long> {
    CourseSectionEntity saveAndFlush(CourseSectionEntity section);

    boolean existsBySemesterIdAndCode(long semesterId, String code);

    @Transactional
    @Modifying
    @Query("""
            update CourseSectionEntity section
            set section.subjectId = :subjectId, section.code = :code, section.capacity = :capacity,
                section.sessionsPerWeek = :sessionsPerWeek, section.periodsPerSession = :periodsPerSession,
                section.requiredRoomType = :requiredRoomType, section.startDate = :startDate,
                section.endDate = :endDate, section.version = section.version + 1,
                section.updatedAt = local datetime
            where section.id = :sectionId
            """)
    void updateDraft(long sectionId, long subjectId, String code, int capacity, short sessionsPerWeek,
                     short periodsPerSession, String requiredRoomType, LocalDate startDate, LocalDate endDate);

    @Transactional
    @Modifying
    @Query("""
            update CourseSectionEntity section
            set section.status = 'CANCELLED', section.version = section.version + 1,
                section.updatedAt = local datetime
            where section.id = :sectionId
            """)
    void cancelDraft(long sectionId);

    @Transactional
    @Modifying
    @Query("""
            update CourseSectionEntity section
            set section.version = section.version + 1, section.updatedAt = local datetime
            where section.id = :sectionId
            """)
    void touch(long sectionId);

    @Transactional
    @Modifying
    @Query("""
            update CourseSectionEntity section
            set section.status = 'OPEN', section.version = section.version + 1,
                section.updatedAt = local datetime
            where section.id = :sectionId
            """)
    void open(long sectionId);
}
