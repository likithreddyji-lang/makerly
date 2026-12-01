package com.makerly.repository;

import com.makerly.entity.SellerProfile;
import com.makerly.entity.SellerStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SellerProfileRepository extends JpaRepository<SellerProfile, Long> {
    Optional<SellerProfile> findByUserId(Long userId);
    List<SellerProfile> findByStatusOrderByCreatedAtAsc(SellerStatus status);
    List<SellerProfile> findAllByOrderByCreatedAtDesc();
}
