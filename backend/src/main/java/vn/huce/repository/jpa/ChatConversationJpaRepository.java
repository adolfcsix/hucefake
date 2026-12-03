package vn.huce.repository.jpa;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.transaction.annotation.Transactional;
import vn.huce.model.ChatConversationSnapshot;

public interface ChatConversationJpaRepository extends Repository<ChatConversationEntity, Long> {
    ChatConversationEntity saveAndFlush(ChatConversationEntity conversation);

    Optional<ChatConversationSnapshot> findByIdAndUserIdAndRoleAndStaffIdAndUnitId(
            long id, long userId, String role, Long staffId, Long unitId);

    @Query("""
            select conversation.id as id, conversation.title as title, conversation.updatedAt as updatedAt
            from ChatConversationEntity conversation
            where conversation.userId = :userId and conversation.role = :role
                and conversation.staffId is not distinct from :staffId
                and conversation.unitId is not distinct from :unitId
                and locate(lower(:search), lower(conversation.title)) > 0
            order by function('date_trunc', 'milliseconds', conversation.updatedAt) desc, conversation.id desc
            limit 20
            """)
    List<ConversationView> findOwnedConversations(long userId, String role, Long staffId, Long unitId, String search);

    interface ConversationView {
        long getId();
        String getTitle();
        Instant getUpdatedAt();
    }

    @Transactional
    @Modifying
    @Query("update ChatConversationEntity set updatedAt = instant where id = :id")
    void touch(long id);
}
