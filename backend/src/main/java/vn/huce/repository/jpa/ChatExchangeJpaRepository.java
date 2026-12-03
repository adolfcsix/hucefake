package vn.huce.repository.jpa;

import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

public interface ChatExchangeJpaRepository extends Repository<ChatExchangeEntity, Long> {
    ChatExchangeEntity saveAndFlush(ChatExchangeEntity exchange);

    interface ExchangeView {
        long getId();
        String getQuestion();
        Instant getCreatedAt();
        String getReply();
        String getResult();
        boolean getCancelled();
        boolean getExpired();
    }

    @Query("""
            select exchange.id as id, exchange.question as question, exchange.createdAt as createdAt,
                exchange.reply as reply, proposal.result as result,
                (proposal.cancelledAt is not null) as cancelled,
                coalesce(proposal.expiresAt <= instant, false) as expired
            from ChatExchangeEntity exchange
            left join ProposalEntity proposal on proposal.id = exchange.proposalId
            where exchange.conversationId = :conversationId
            order by exchange.id desc
            limit 60
            """)
    List<ExchangeView> findHistory(long conversationId);

    @Query("""
            select cast(function('jsonb_extract_path_text', exchange.reply, 'intent') as String)
            from ChatExchangeEntity exchange
            where exchange.conversationId = :conversationId
            order by exchange.id desc
            limit 1
            """)
    String previousIntent(long conversationId);

    @Query("""
            select count(exchange) > 0 from ChatExchangeEntity exchange
            join ChatConversationEntity conversation on conversation.id = exchange.conversationId
            where exchange.proposalId = :proposalId
                and (conversation.userId <> :userId or conversation.role <> :role
                    or conversation.staffId is distinct from :staffId
                    or conversation.unitId is distinct from :unitId)
            """)
    boolean hasDifferentConversationScope(long proposalId, long userId, String role, Long staffId, Long unitId);
}
