package vn.huce.repository.jpa;

import java.time.Instant;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import vn.huce.Accounts.Actor;

@Entity
@Table(name = "chat_conversations")
public class ChatConversationEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private long userId;
    private String role;
    private Long staffId;
    private Long unitId;
    private String title;

    @Column(insertable = false)
    private Instant updatedAt;

    protected ChatConversationEntity() {
    }

    public ChatConversationEntity(Actor actor, String title) {
        userId = actor.id();
        role = actor.role();
        staffId = actor.staffId();
        unitId = actor.unitId();
        this.title = title;
    }

    public long id() {
        return id;
    }
}
