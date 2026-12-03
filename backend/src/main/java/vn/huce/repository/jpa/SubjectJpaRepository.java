package vn.huce.repository.jpa;

import java.util.List;
import java.util.Optional;
import org.springframework.data.repository.Repository;
import vn.huce.model.SectionSubject;

public interface SubjectJpaRepository extends Repository<SubjectEntity, Long> {
    record Subject(long id, String code, String name) {
    }

    Optional<SectionSubject> findSubjectById(long id);

    List<SectionSubject> findByManagingUnitIdAndStatusAndCodeIn(
            long managingUnitId, String status, List<String> codes);

    List<Subject> findByStatusOrderByCode(String status);

    List<Subject> findByStatusAndManagingUnitIdOrderByCode(String status, long managingUnitId);
}
