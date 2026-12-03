package vn.huce.repository.jpa;

import java.time.LocalDate;
import vn.huce.model.HolidayDraft;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "non_teaching_days")
public class NonTeachingDayEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long campusId;
    private LocalDate startDate;
    private LocalDate endDate;
    private String name;
    private long createdBy;

    protected NonTeachingDayEntity() {
    }

    public NonTeachingDayEntity(HolidayDraft draft, long createdBy) {
        campusId = draft.campusId();
        startDate = draft.startDate();
        endDate = draft.endDate();
        name = draft.name();
        this.createdBy = createdBy;
    }

    public long id() {
        return id;
    }
}
