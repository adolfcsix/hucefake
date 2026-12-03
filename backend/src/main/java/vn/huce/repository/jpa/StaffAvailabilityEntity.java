package vn.huce.repository.jpa;

import vn.huce.model.AvailabilityEntry;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "staff_availability")
public class StaffAvailabilityEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private long staffId;
    private long semesterId;
    private short dayOfWeek;
    private short periodFrom;
    private short periodTo;
    private String kind;
    private String reason;

    protected StaffAvailabilityEntity() {
    }

    public StaffAvailabilityEntity(long staffId, long semesterId, AvailabilityEntry entry) {
        this.staffId = staffId;
        this.semesterId = semesterId;
        dayOfWeek = (short) entry.dayOfWeek();
        periodFrom = (short) entry.periodFrom();
        periodTo = (short) entry.periodTo();
        kind = entry.kind().name();
        reason = entry.reason();
    }
}
