package vn.huce.repository.jpa;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.Optional;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.transaction.annotation.Transactional;
import vn.huce.model.ScheduleRunSnapshot;
import vn.huce.model.ScheduleRunStatus;

public interface ScheduleRunJpaRepository extends Repository<ScheduleRunEntity, Long> {
    ScheduleRunEntity saveAndFlush(ScheduleRunEntity run);

    Optional<ScheduleRunSnapshot> findRunById(long id);

    boolean existsBySemesterIdAndStatusIn(long semesterId, Collection<ScheduleRunStatus> statuses);

    boolean existsByIdAndStatus(long id, ScheduleRunStatus status);

    @Transactional
    @Modifying
    @Query("update ScheduleRunEntity set status = :status where id = :id")
    void changeStatus(long id, ScheduleRunStatus status);

    @Transactional
    @Modifying
    @Query("""
            update ScheduleRunEntity set status = COMPLETED, generationsRun = :generation,
                hardViolations = :hard, softPenalty = :soft, fitness = :fitness, finishedAt = local datetime
            where id = :id
            """)
    void complete(long id, int generation, int hard, BigDecimal soft, double fitness);

    @Transactional
    @Modifying
    @Query("""
            update ScheduleRunEntity set status = FAILED, message = :message, finishedAt = local datetime
            where id = :id and status = RUNNING
            """)
    void failRunning(long id, String message);

    @Modifying
    @Query("""
            update ScheduleRunEntity set generationsRun = :generation
            where id = :id and status = RUNNING and generationsRun <= :generation
            """)
    int advanceProgress(long id, int generation);

    @Transactional
    @Modifying
    @Query("""
            update ScheduleRunEntity set status = FAILED, finishedAt = local datetime, message = :message
            where status = RUNNING and startedAt < local datetime - 10 minute
            """)
    void failInterrupted(String message);
}
