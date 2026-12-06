package com.findit.findit.repository;

import com.findit.findit.entity.VibeIntent;
import com.findit.findit.entity.VibeProfile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface VibeProfileRepository extends JpaRepository<VibeProfile, Long> {

    @EntityGraph(attributePaths = {"user"})
    Optional<VibeProfile> findByUserId(Long userId);

    @EntityGraph(attributePaths = {"user"})
    @Query("""
        SELECT vp FROM VibeProfile vp
        WHERE vp.active = true
          AND vp.user.status = com.findit.findit.entity.UserStatus.ACTIVE
          AND (:intent IS NULL OR vp.intent = :intent OR vp.intent = com.findit.findit.entity.VibeIntent.ALL)
          AND (:q IS NULL OR :q = '' OR
               LOWER(COALESCE(vp.displayAlias, vp.user.fullName)) LIKE LOWER(CONCAT('%', :q, '%')) OR
               LOWER(vp.department) LIKE LOWER(CONCAT('%', :q, '%')) OR
               LOWER(vp.interests) LIKE LOWER(CONCAT('%', :q, '%')) OR
               LOWER(vp.bio) LIKE LOWER(CONCAT('%', :q, '%')) OR
               LOWER(COALESCE(vp.favoriteFood, '')) LIKE LOWER(CONCAT('%', :q, '%')))
        ORDER BY vp.updatedAt DESC
    """)
    Page<VibeProfile> searchActiveProfiles(
            @Param("intent") VibeIntent intent,
            @Param("q") String q,
            Pageable pageable);
}
