package vn.huce.repository.jpa;

import java.time.LocalDate;
import java.time.LocalTime;
import vn.huce.model.PeriodDraft;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "period_definitions")
public class TeachingPeriodEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private long campusId;
    private short periodNo;
    private LocalTime startTime;
    private LocalTime endTime;
    private String shift;
    private LocalDate effectiveFrom;
    private LocalDate effectiveTo;
    private String status = "ACTIVE";

    protected TeachingPeriodEntity() {
    }

    public TeachingPeriodEntity(PeriodDraft draft) {
        campusId = draft.campusId();
        periodNo = (short) draft.periodNumber();
        startTime = draft.startTime();
        endTime = draft.endTime();
        shift = draft.shift();
        effectiveFrom = draft.effectiveFrom();
    }

    public long id() {
        return id;
    }
}
