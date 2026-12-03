package vn.huce.repository.jpa;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.repository.Repository;

public interface SemesterJpaRepository extends Repository<SemesterEntity, Long> {
    record Semester(long id, long yearId, String code, LocalDate startDate, LocalDate endDate, String status) {
    }

    boolean existsById(long id);

    Optional<Semester> findSemesterById(long id);

    List<Semester> findAllByOrderByStartDateDescIdDesc();
}
