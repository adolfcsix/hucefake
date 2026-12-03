package vn.huce.repository;

import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.stereotype.Repository;
import vn.huce.Accounts.Actor;
import vn.huce.exception.ApiFailure;
import vn.huce.model.ProposalAction;
import vn.huce.model.ProposalSnapshot;
import vn.huce.repository.jpa.ChatExchangeJpaRepository;
import vn.huce.repository.jpa.ProposalEntity;
import vn.huce.repository.jpa.ProposalJpaRepository;
import vn.huce.repository.jpa.ScheduleRunItemJpaRepository;

@Repository
public class ProposalRepository {
    private static final DateTimeFormatter UTC_MILLIS = new DateTimeFormatterBuilder().appendInstant(3).toFormatter();

    private final ProposalJpaRepository proposals;
    private final ChatExchangeJpaRepository exchanges;
    private final ScheduleRunItemJpaRepository runItems;

    public ProposalRepository(ProposalJpaRepository proposals, ChatExchangeJpaRepository exchanges,
                              ScheduleRunItemJpaRepository runItems) {
        this.proposals = proposals;
        this.exchanges = exchanges;
        this.runItems = runItems;
    }

    public long countRunItems(long runId) {
        return runItems.countByRunId(runId);
    }

    public Map<String, Object> insert(long actorId, Long semesterId, String action, Long runId, String parametersJson) {
        var proposal = proposals.saveAndFlush(new ProposalEntity(
                actorId, semesterId, ProposalAction.valueOf(action), runId, parametersJson));
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("id", proposal.id());
        response.put("expires_at", UTC_MILLIS.format(proposal.expiresAt()));
        return response;
    }

    public ProposalSnapshot lock(long proposalId) {
        var proposal = proposals.findLockedById(proposalId)
                .orElseThrow(() -> new ApiFailure(404, "NOT_FOUND", "Không tìm thấy dữ liệu."));
        // Read PostgreSQL's clock after acquiring the lock, so time spent waiting counts toward expiration.
        return proposal.snapshot(proposals.expiredAtDatabaseClock(proposalId));
    }

    public boolean hasDifferentConversationScope(long proposalId, Actor actor) {
        return exchanges.hasDifferentConversationScope(
                proposalId, actor.id(), actor.role(), actor.staffId(), actor.unitId());
    }

    public void confirm(long proposalId, String resultJson) {
        proposals.confirm(proposalId, resultJson);
    }

    public void cancel(long proposalId) {
        proposals.cancel(proposalId);
    }
}
