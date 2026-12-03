package vn.huce.repository.jpa;

import org.springframework.data.repository.Repository;

public interface ClassSessionJpaRepository extends Repository<ClassSessionEntity, Long> {
    ClassSessionEntity save(ClassSessionEntity session);
}
