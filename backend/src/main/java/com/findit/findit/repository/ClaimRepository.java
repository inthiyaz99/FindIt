package com.findit.findit.repository;

import com.findit.findit.entity.Claim;
import com.findit.findit.entity.ClaimStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ClaimRepository extends JpaRepository<Claim, Long> {

    @EntityGraph(attributePaths = {"item", "item.reporter", "claimant", "reviewedBy"})
    Optional<Claim> findWithDetailsById(Long id);

    boolean existsByItemIdAndClaimantIdAndStatusIn(Long itemId, Long claimantId, Collection<ClaimStatus> statuses);

    @EntityGraph(attributePaths = {"item", "item.reporter", "claimant", "reviewedBy"})
    List<Claim> findByClaimantIdOrderByCreatedAtDesc(Long claimantId);

    @EntityGraph(attributePaths = {"item", "item.reporter", "claimant", "reviewedBy"})
    @Query("SELECT c FROM Claim c WHERE c.item.reporter.id = :ownerId ORDER BY c.createdAt DESC")
    List<Claim> findReceivedByItemOwner(@Param("ownerId") Long ownerId);

    @EntityGraph(attributePaths = {"item", "item.reporter", "claimant", "reviewedBy"})
    List<Claim> findByItemIdAndStatusIn(Long itemId, Collection<ClaimStatus> statuses);

    @EntityGraph(attributePaths = {"item", "item.reporter", "claimant", "reviewedBy"})
    Page<Claim> findAllByOrderByCreatedAtDesc(Pageable pageable);

    @EntityGraph(attributePaths = {"item", "item.reporter", "claimant", "reviewedBy"})
    Page<Claim> findByStatusOrderByCreatedAtDesc(ClaimStatus status, Pageable pageable);

    long countByStatus(ClaimStatus status);

    long countByClaimantId(Long claimantId);

    @Query("SELECT COUNT(c) FROM Claim c WHERE c.item.reporter.id = :ownerId")
    long countReceivedByOwner(@Param("ownerId") Long ownerId);
}
