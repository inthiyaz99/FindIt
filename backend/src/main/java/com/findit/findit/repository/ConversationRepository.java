package com.findit.findit.repository;

import com.findit.findit.entity.Conversation;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ConversationRepository extends JpaRepository<Conversation, Long> {

    @EntityGraph(attributePaths = {"item", "starter", "owner"})
    Optional<Conversation> findByItemIdAndStarterId(Long itemId, Long starterId);

    @EntityGraph(attributePaths = {"item", "starter", "owner"})
    Optional<Conversation> findWithParticipantsById(Long id);

    @EntityGraph(attributePaths = {"item", "starter", "owner"})
    @Query("""
        SELECT c FROM Conversation c
        WHERE c.starter.id = :userId OR c.owner.id = :userId
        ORDER BY COALESCE(c.lastMessageAt, c.createdAt) DESC
    """)
    List<Conversation> findAllForUser(@Param("userId") Long userId);

    long countByStarterIdOrOwnerId(Long starterId, Long ownerId);
}
