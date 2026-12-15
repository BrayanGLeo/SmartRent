package com.smartrent.report.controller;

import com.smartrent.report.service.ReportService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReportControllerTest {

    @Mock
    private ReportService reportService;

    @InjectMocks
    private ReportController reportController;

    @Test
    void getKpis_returnsDailyRentalsAndSummaries() {
        Map<String, Object> summary = Map.of(
                "range", "last7d",
                "dailyRentals", 10,
                "totalRentals", 10,
                "rentalsPerDay", List.of(0, 0, 0, 0, 0, 0, 10),
                "labels", List.of("Lun", "Mar", "Mié", "Jue", "Vie", "Sáb", "Dom"),
                "rentalsByStatus", Map.of("SOLICITADO", 4, "APROBADO", 6),
                "catalogSummary", Map.of("totalEvents", 3)
        );
        when(reportService.getKpiSummary("last7d")).thenReturn(summary);

        ResponseEntity<Map<String, Object>> response = reportController.getKpis("last7d");

        assertEquals(200, response.getStatusCode().value());
        Map<String, Object> body = java.util.Objects.requireNonNull(response.getBody());
        assertEquals(10, body.get("dailyRentals"));
        assertEquals(Map.of("SOLICITADO", 4, "APROBADO", 6), body.get("rentalsByStatus"));
        assertEquals(Map.of("totalEvents", 3), body.get("catalogSummary"));
    }

    @Test
    void getTopServices_returnsList() {
        when(reportService.getTopServices("last30d")).thenReturn(List.of(
                Map.entry("Excavadora", 5)
        ));

        ResponseEntity<Object> response = reportController.getTopServices("last30d");

        assertEquals(200, response.getStatusCode().value());
        java.util.Objects.requireNonNull(response.getBody());
    }

    @Test
    void getCatalogActivity_returnsSummary() {
        when(reportService.getCatalogActivitySummary()).thenReturn(Map.of("totalEvents", 7, "trackedMachines", 4));

        ResponseEntity<Map<String, Object>> response = reportController.getCatalogActivity();

        assertEquals(200, response.getStatusCode().value());
        Map<String, Object> body = java.util.Objects.requireNonNull(response.getBody());
        assertEquals(7, body.get("totalEvents"));
    }
}
