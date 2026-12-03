package vn.huce.repository.jpa;

import java.time.Instant;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.Generated;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "chat_exchanges")
public class ChatExchangeEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private long conversationId;
    private String question;

    @JdbcTypeCode(SqlTypes.JSON)
    private String reply;

    private Long proposalId;

    @Generated
    @Column(insertable = false, updatable = false)
    private Instant createdAt;

    protected ChatExchangeEntity() {
    }

    public ChatExchangeEntity(long conversationId, String question, String reply, Long proposalId) {
        this.conversationId = conversationId;
        this.question = question;
        this.reply = reply;
        this.proposalId = proposalId;
    }

    public long id() {
        return id;
    }

    public Instant createdAt() {
        return createdAt;
    }
}
