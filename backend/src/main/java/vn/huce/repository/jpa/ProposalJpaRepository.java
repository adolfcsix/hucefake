package vn.huce.repository.jpa;

import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.transaction.annotation.Transactional;

public interface ProposalJpaRepository extends Repository<ProposalEntity, Long> {
    ProposalEntity saveAndFlush(ProposalEntity proposal);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<ProposalEntity> findLockedById(long id);

    @Query("""
            select proposal.expiresAt <= cast(function('clock_timestamp') as Instant)
            from ProposalEntity proposal where proposal.id = :id
            """)
    boolean expiredAtDatabaseClock(long id);

    @Transactional
    @Modifying
    @Query("update ProposalEntity set result = :result, confirmedAt = instant where id = :id")
    void confirm(long id, String result);

    @Transactional
    @Modifying
    @Query("update ProposalEntity set cancelledAt = coalesce(cancelledAt, instant) where id = :id")
    void cancel(long id);
}
