package com.makerly.repository;

import com.makerly.entity.ReturnPolicyDefault;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ReturnPolicyDefaultRepository extends JpaRepository<ReturnPolicyDefault, Long> {
    Optional<ReturnPolicyDefault> findByCategoryId(Long categoryId);
}
