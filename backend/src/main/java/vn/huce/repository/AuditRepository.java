package vn.huce.repository;

import org.springframework.stereotype.Repository;
import vn.huce.Accounts.Actor;
import vn.huce.repository.jpa.AuditEventEntity;
import vn.huce.repository.jpa.AuditEventJpaRepository;

@Repository
public class AuditRepository {
    private final AuditEventJpaRepository events;

    public AuditRepository(AuditEventJpaRepository events) {
        this.events = events;
    }

    public void record(Actor actor, String action, String entityType, long entityId) {
        events.saveAndFlush(new AuditEventEntity(actor.id(), action, entityType, entityId));
    }
}
