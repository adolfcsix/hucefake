package vn.huce.repository.jpa;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.transaction.annotation.Transactional;
import vn.huce.model.PeriodRevision;

public interface TeachingPeriodJpaRepository extends Repository<TeachingPeriodEntity, Long> {
    record Period(long id, long campusId, short periodNo, LocalTime startTime, LocalTime endTime, String shift,
                  LocalDate effectiveFrom, LocalDate effectiveTo) {
    }

    List<Period> findAllByOrderByCampusIdAscPeriodNoAscEffectiveFromDesc();

    Optional<PeriodRevision> findFirstByCampusIdAndPeriodNoOrderByEffectiveFromDesc(long campusId, short periodNo);

    TeachingPeriodEntity saveAndFlush(TeachingPeriodEntity period);

    @Transactional
    @Modifying
    @Query("update TeachingPeriodEntity set effectiveTo = :effectiveTo where id = :id")
    void close(long id, LocalDate effectiveTo);
}
