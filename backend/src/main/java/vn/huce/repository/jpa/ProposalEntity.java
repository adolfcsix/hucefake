package vn.huce.repository.jpa;

import java.time.Instant;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "ai_proposals")
public class ProposalEntity {
    @Id
    private Long id;

    @JdbcTypeCode(SqlTypes.JSON)
    private String result;

    private Instant cancelledAt;
    private Instant expiresAt;

    protected ProposalEntity() {
    }
}
