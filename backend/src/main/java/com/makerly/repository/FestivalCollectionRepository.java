package com.makerly.repository;

import com.makerly.entity.FestivalCollection;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface FestivalCollectionRepository extends JpaRepository<FestivalCollection, Long> {
    Optional<FestivalCollection> findBySlug(String slug);
    boolean existsBySlug(String slug);

    @Query("""
            SELECT c FROM FestivalCollection c
            WHERE c.active = true AND c.startDate <= :now AND c.endDate >= :now
            ORDER BY c.startDate DESC
            """)
    List<FestivalCollection> findActiveAt(@Param("now") Instant now);
}
