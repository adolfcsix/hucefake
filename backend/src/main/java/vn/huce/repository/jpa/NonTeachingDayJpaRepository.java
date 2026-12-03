package vn.huce.repository.jpa;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.transaction.annotation.Transactional;
import vn.huce.model.NonTeachingDay;

public interface NonTeachingDayJpaRepository extends Repository<NonTeachingDayEntity, Long> {
    record Holiday(long id, Long campusId, LocalDate startDate, LocalDate endDate, String name, long createdBy) {
    }

    List<Holiday> findAllByOrderByStartDateDesc();

    List<NonTeachingDay> findAllBy();

    Optional<Holiday> findHolidayById(long id);

    NonTeachingDayEntity saveAndFlush(NonTeachingDayEntity holiday);

    @Transactional
    @Modifying
    @Query("""
            update NonTeachingDayEntity set campusId = :campusId, startDate = :startDate, endDate = :endDate, name = :name
            where id = :id
            """)
    int updateDetails(long id, Long campusId, LocalDate startDate, LocalDate endDate, String name);
}
