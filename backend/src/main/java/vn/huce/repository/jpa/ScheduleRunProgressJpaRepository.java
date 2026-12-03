package vn.huce.repository.jpa;

import java.math.BigDecimal;
import java.util.List;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

public interface ScheduleRunProgressJpaRepository extends Repository<ScheduleRunProgressEntity, ScheduleRunProgressId> {
    record Progress(int generation, int hardViolations, BigDecimal softPenalty) {
    }

    List<Progress> findByRunIdOrderByGenerationAsc(long runId);

    @Modifying
    @Query("""
            insert into ScheduleRunProgressEntity (runId, generation, hardViolations, softPenalty)
            values (:runId, :generation, :hard, :soft)
            on conflict (runId, generation) do update
            set hardViolations = excluded.hardViolations, softPenalty = excluded.softPenalty
            """)
    void upsert(long runId, int generation, int hard, BigDecimal soft);
}
