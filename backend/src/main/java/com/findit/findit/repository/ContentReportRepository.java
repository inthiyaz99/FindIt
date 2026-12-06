package com.findit.findit.repository;

import com.findit.findit.entity.ContentReport;
import com.findit.findit.entity.ReportStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ContentReportRepository extends JpaRepository<ContentReport, Long> {

    @EntityGraph(attributePaths = {"item", "claim", "reporter", "resolvedBy"})
    Page<ContentReport> findAllByOrderByCreatedAtDesc(Pageable pageable);

    @EntityGraph(attributePaths = {"item", "claim", "reporter", "resolvedBy"})
    Page<ContentReport> findByStatusOrderByCreatedAtDesc(ReportStatus status, Pageable pageable);

    @EntityGraph(attributePaths = {"item", "claim", "reporter", "resolvedBy"})
    Optional<ContentReport> findWithDetailsById(Long id);

    long countByStatus(ReportStatus status);
}
