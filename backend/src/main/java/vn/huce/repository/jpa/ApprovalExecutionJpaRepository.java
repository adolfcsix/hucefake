package vn.huce.repository.jpa;

import java.util.Optional;
import org.springframework.data.repository.Repository;

public interface ApprovalExecutionJpaRepository extends Repository<ApprovalExecutionEntity, Long> {
    record ExecutionResult(String result) {
    }

    Optional<ExecutionResult> findByApprovalRequestId(long approvalRequestId);

    ApprovalExecutionEntity save(ApprovalExecutionEntity execution);
}
