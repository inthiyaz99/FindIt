package com.findit.findit.repository;

import com.findit.findit.entity.Message;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface MessageRepository extends JpaRepository<Message, Long> {

    @EntityGraph(attributePaths = {"sender"})
    List<Message> findByConversationIdOrderByCreatedAtAsc(Long conversationId);

    Optional<Message> findTopByConversationIdOrderByCreatedAtDesc(Long conversationId);

    long countByConversationIdAndSenderIdNotAndReadFalse(Long conversationId, Long userId);

    @Query("""
        SELECT COUNT(m) FROM Message m
        WHERE (m.conversation.starter.id = :userId OR m.conversation.owner.id = :userId)
          AND m.sender.id <> :userId
          AND m.read = false
    """)
    long countTotalUnreadForUser(@Param("userId") Long userId);

    @Modifying
    @Query("""
        UPDATE Message m
        SET m.read = true, m.readAt = :readAt
        WHERE m.conversation.id = :conversationId
          AND m.sender.id <> :readerId
          AND m.read = false
    """)
    int markConversationAsRead(@Param("conversationId") Long conversationId,
                               @Param("readerId") Long readerId,
                               @Param("readAt") Instant readAt);
}
