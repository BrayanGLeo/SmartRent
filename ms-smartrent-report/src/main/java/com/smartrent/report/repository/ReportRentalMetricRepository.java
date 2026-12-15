package com.smartrent.report.repository;

import com.smartrent.report.entity.ReportRentalMetric;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface ReportRentalMetricRepository extends JpaRepository<ReportRentalMetric, Long> {
    List<ReportRentalMetric> findByEventDateGreaterThanEqual(LocalDate fromDate);
}
