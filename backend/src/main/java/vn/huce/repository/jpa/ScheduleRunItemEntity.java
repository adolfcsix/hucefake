package vn.huce.repository.jpa;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "schedule_run_items")
public class ScheduleRunItemEntity {
    @Id
    private Long id;

    private long runId;

    protected ScheduleRunItemEntity() {
    }
}
