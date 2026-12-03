package vn.huce.repository;

import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Repository;
import vn.huce.Accounts.Actor;
import vn.huce.exception.ApiFailure;
import vn.huce.model.ChatConversationSnapshot;
import vn.huce.model.ChatExchangeReceipt;
import vn.huce.model.ChatExchangeSnapshot;
import vn.huce.model.ChatSemester;
import vn.huce.repository.jpa.ChatConversationEntity;
import vn.huce.repository.jpa.ChatConversationJpaRepository;
import vn.huce.repository.jpa.ChatExchangeEntity;
import vn.huce.repository.jpa.ChatExchangeJpaRepository;
import vn.huce.repository.jpa.SemesterJpaRepository;

@Repository
public class ChatRepository {
    private static final DateTimeFormatter UTC_MILLIS = new DateTimeFormatterBuilder().appendInstant(3).toFormatter();

    private final ChatConversationJpaRepository conversations;
    private final ChatExchangeJpaRepository exchanges;
    private final SemesterJpaRepository semesters;

    public ChatRepository(ChatConversationJpaRepository conversations, ChatExchangeJpaRepository exchanges,
                          SemesterJpaRepository semesters) {
        this.conversations = conversations;
        this.exchanges = exchanges;
        this.semesters = semesters;
    }

    public List<Map<String, Object>> conversations(Actor actor, String search) {
        return conversations.findOwnedConversations(actor.id(), actor.role(), actor.staffId(), actor.unitId(), search)
                .stream().map(conversation -> Map.<String, Object>of(
                        "id", conversation.getId(), "title", conversation.getTitle(),
                        "updated_at", format(conversation.getUpdatedAt())))
                .toList();
    }

    public ChatConversationSnapshot findOwned(Actor actor, long conversationId) {
        return conversations.findByIdAndUserIdAndRoleAndStaffIdAndUnitId(
                        conversationId, actor.id(), actor.role(), actor.staffId(), actor.unitId())
                .orElseThrow(ChatRepository::notFound);
    }

    public List<ChatExchangeSnapshot> exchanges(long conversationId) {
        return exchanges.findHistory(conversationId).stream().map(exchange -> new ChatExchangeSnapshot(
                exchange.getId(), exchange.getQuestion(), format(exchange.getCreatedAt()), exchange.getReply(),
                exchange.getResult(), exchange.getCancelled(), exchange.getExpired()))
                .toList();
    }

    public String previousIntent(long conversationId) {
        return exchanges.previousIntent(conversationId);
    }

    public ChatSemester semester(long semesterId) {
        return semesters.findSemesterById(semesterId)
                .map(semester -> new ChatSemester(semester.id(), semester.code(), semester.startDate(), semester.endDate()))
                .orElseThrow(ChatRepository::notFound);
    }

    public long createConversation(Actor actor, String title) {
        return conversations.saveAndFlush(new ChatConversationEntity(actor, title)).id();
    }

    public ChatExchangeReceipt insertExchange(long conversationId, String question, String replyJson, Object proposalId) {
        Long proposal = proposalId == null ? null : ((Number) proposalId).longValue();
        var exchange = exchanges.saveAndFlush(new ChatExchangeEntity(conversationId, question, replyJson, proposal));
        return new ChatExchangeReceipt(exchange.id(), format(exchange.createdAt()));
    }

    public void touch(long conversationId) {
        conversations.touch(conversationId);
    }

    private static ApiFailure notFound() {
        return new ApiFailure(404, "NOT_FOUND", "Không tìm thấy dữ liệu.");
    }

    private static String format(Instant time) {
        return UTC_MILLIS.format(time);
    }
}
