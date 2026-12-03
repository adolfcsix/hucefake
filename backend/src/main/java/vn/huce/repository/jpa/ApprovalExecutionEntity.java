package vn.huce.repository.jpa;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "execution_records")
public class ApprovalExecutionEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private long approvalRequestId;
    private String idempotencyKey;

    @JdbcTypeCode(SqlTypes.JSON)
    private String result;

    protected ApprovalExecutionEntity() {
    }

    public ApprovalExecutionEntity(long approvalRequestId, String idempotencyKey, String result) {
        this.approvalRequestId = approvalRequestId;
        this.idempotencyKey = idempotencyKey;
        this.result = result;
    }
}
