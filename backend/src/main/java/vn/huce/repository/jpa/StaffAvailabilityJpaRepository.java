package vn.huce.repository.jpa;

import java.util.List;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

public interface StaffAvailabilityJpaRepository extends Repository<StaffAvailabilityEntity, Long> {
    record Availability(long id, long staffId, long semesterId, short dayOfWeek,
                        short periodFrom, short periodTo, String kind, String reason) {
    }

    List<Availability> findAllByStaffIdAndSemesterIdOrderByDayOfWeekAscPeriodFromAscIdAsc(
            long staffId, long semesterId);

    List<Availability> findAllByOrderByIdAsc();

    @Modifying
    @Query("delete from StaffAvailabilityEntity where staffId = :staffId and semesterId = :semesterId")
    void deleteForSemester(long staffId, long semesterId);

    List<StaffAvailabilityEntity> saveAllAndFlush(Iterable<StaffAvailabilityEntity> entries);
}
