package vn.huce.repository.jpa;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "work_items")
public class WorkItemEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String kind = "TIMETABLE";
    private long createdBy;
    private String status = "PENDING";

    protected WorkItemEntity() {
    }

    public WorkItemEntity(long createdBy) {
        this.createdBy = createdBy;
    }

    public long id() {
        return id;
    }
}
