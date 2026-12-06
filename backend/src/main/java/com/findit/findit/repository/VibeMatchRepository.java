package com.findit.findit.repository;

import com.findit.findit.entity.VibeMatch;
import com.findit.findit.entity.VibeMatchStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface VibeMatchRepository extends JpaRepository<VibeMatch, Long> {

    @EntityGraph(attributePaths = {"sender", "receiver"})
    Optional<VibeMatch> findBySenderIdAndReceiverId(Long senderId, Long receiverId);

    @EntityGraph(attributePaths = {"sender", "receiver"})
    Optional<VibeMatch> findWithUsersById(Long id);

    @EntityGraph(attributePaths = {"sender", "receiver"})
    @Query("""
        SELECT vm FROM VibeMatch vm
        WHERE vm.sender.id = :userId OR vm.receiver.id = :userId
        ORDER BY vm.updatedAt DESC
    """)
    List<VibeMatch> findAllForUser(@Param("userId") Long userId);

    @EntityGraph(attributePaths = {"sender", "receiver"})
    @Query("""
        SELECT vm FROM VibeMatch vm
        WHERE (vm.sender.id = :userId OR vm.receiver.id = :userId)
          AND vm.status = :status
        ORDER BY vm.updatedAt DESC
    """)
    List<VibeMatch> findAllForUserByStatus(@Param("userId") Long userId, @Param("status") VibeMatchStatus status);
}
