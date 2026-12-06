package com.findit.findit.repository;

import com.findit.findit.entity.CanteenSpot;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CanteenSpotRepository extends JpaRepository<CanteenSpot, Long> {
    List<CanteenSpot> findByActiveTrueOrderByIdAsc();
}
