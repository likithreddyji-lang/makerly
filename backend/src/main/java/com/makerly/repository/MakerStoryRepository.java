package com.makerly.repository;

import com.makerly.entity.MakerStory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface MakerStoryRepository extends JpaRepository<MakerStory, Long> {
    Optional<MakerStory> findBySellerId(Long sellerId);
}
