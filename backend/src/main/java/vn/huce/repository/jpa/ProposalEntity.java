package vn.huce.repository.jpa;

import java.time.Instant;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.Generated;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import vn.huce.model.ProposalAction;
import vn.huce.model.ProposalSnapshot;

@Entity
@Table(name = "ai_proposals")
public class ProposalEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private long requestedBy;
    private Long semesterId;
    private Long runId;

    @Enumerated(EnumType.STRING)
    private ProposalAction action;

    @JdbcTypeCode(SqlTypes.JSON)
    private String parameters;

    @JdbcTypeCode(SqlTypes.JSON)
    private String result;

    private Instant cancelledAt;
    private Instant confirmedAt;

    @Generated
    @Column(insertable = false, updatable = false)
    private Instant expiresAt;

    protected ProposalEntity() {
    }

    public ProposalEntity(long requestedBy, Long semesterId, ProposalAction action, Long runId, String parameters) {
        this.requestedBy = requestedBy;
        this.semesterId = semesterId;
        this.action = action;
        this.runId = runId;
        this.parameters = parameters;
    }

    public long id() {
        return id;
    }

    public Instant expiresAt() {
        return expiresAt;
    }

    public ProposalSnapshot snapshot(boolean expired) {
        return new ProposalSnapshot(requestedBy, semesterId, runId, action, parameters, result,
                cancelledAt != null, expired);
    }
}
