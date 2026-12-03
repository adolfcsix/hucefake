package vn.huce.repository.jpa;

import org.springframework.data.repository.Repository;

public interface AuditEventJpaRepository extends Repository<AuditEventEntity, Long> {
    AuditEventEntity saveAndFlush(AuditEventEntity event);
}
