package vn.huce.repository.jpa;

import org.springframework.data.repository.Repository;

public interface ScheduleRunItemJpaRepository extends Repository<ScheduleRunItemEntity, Long> {
    long countByRunId(long runId);
}
