package com.makerly.repository;

import com.makerly.entity.Report;
import com.makerly.entity.ReportStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ReportRepository extends JpaRepository<Report, Long> {
    List<Report> findByStatusOrderByCreatedAtAsc(ReportStatus status);
    List<Report> findAllByOrderByCreatedAtDesc();
}
