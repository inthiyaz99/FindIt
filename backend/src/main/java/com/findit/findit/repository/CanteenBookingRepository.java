package com.findit.findit.repository;

import com.findit.findit.entity.CanteenBooking;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CanteenBookingRepository extends JpaRepository<CanteenBooking, Long> {

    boolean existsByBookingCode(String bookingCode);

    @EntityGraph(attributePaths = {"canteenSpot", "requester", "partner"})
    Optional<CanteenBooking> findWithDetailsById(Long id);

    @EntityGraph(attributePaths = {"canteenSpot", "requester", "partner"})
    @Query("""
        SELECT cb FROM CanteenBooking cb
        WHERE cb.requester.id = :userId OR cb.partner.id = :userId
        ORDER BY cb.bookingDate ASC, cb.createdAt DESC
    """)
    List<CanteenBooking> findAllForUser(@Param("userId") Long userId);
}
