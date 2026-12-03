package vn.huce.repository.jpa;

import java.util.List;
import org.springframework.data.repository.Repository;

public interface ScheduleRunItemJpaRepository extends Repository<ScheduleRunItemEntity, Long> {
    record Placement(long sectionId, Long staffId, long roomId, short dayOfWeek, short periodFrom, short periodCount) {
    }

    long countByRunId(long runId);

    List<Placement> findByRunIdOrderByIdAsc(long runId);

    ScheduleRunItemEntity save(ScheduleRunItemEntity item);
}
