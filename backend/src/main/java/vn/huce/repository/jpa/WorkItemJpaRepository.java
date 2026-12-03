package vn.huce.repository.jpa;

import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.transaction.annotation.Transactional;

public interface WorkItemJpaRepository extends Repository<WorkItemEntity, Long> {
    WorkItemEntity saveAndFlush(WorkItemEntity item);

    @Transactional
    @Modifying
    @Query("update WorkItemEntity set status = :status where id = :id")
    void changeStatus(long id, String status);
}
