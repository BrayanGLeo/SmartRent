package com.smartrent.report.repository;

import com.smartrent.report.entity.ReportCatalogMetric;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ReportCatalogMetricRepository extends JpaRepository<ReportCatalogMetric, Long> {
    List<ReportCatalogMetric> findTop20ByOrderByOccurredAtDescIdDesc();
}
