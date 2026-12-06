package com.findit.findit.repository;

import com.findit.findit.entity.Item;
import com.findit.findit.entity.ItemStatus;
import com.findit.findit.entity.ItemType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.Optional;

public interface ItemRepository extends JpaRepository<Item, Long>, JpaSpecificationExecutor<Item> {

    @EntityGraph(attributePaths = {"reporter"})
    Optional<Item> findWithReporterById(Long id);

    boolean existsByPublicCode(String publicCode);

    @EntityGraph(attributePaths = {"reporter"})
    Page<Item> findByReporterIdOrderByCreatedAtDesc(Long reporterId, Pageable pageable);

    @EntityGraph(attributePaths = {"reporter"})
    Page<Item> findByReporterIdAndTypeOrderByCreatedAtDesc(Long reporterId, ItemType type, Pageable pageable);

    List<Item> findTop6ByStatusOrderByCreatedAtDesc(ItemStatus status);

    long countByType(ItemType type);

    long countByStatus(ItemStatus status);

    long countByReporterIdAndType(Long reporterId, ItemType type);

    long countByReporterIdAndStatus(Long reporterId, ItemStatus status);
}
