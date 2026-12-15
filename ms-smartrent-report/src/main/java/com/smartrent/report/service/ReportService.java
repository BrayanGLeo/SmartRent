package com.smartrent.report.service;

import com.smartrent.report.dto.CatalogEventDto;
import com.smartrent.report.dto.RentalEventDto;
import com.smartrent.report.entity.ReportCatalogMetric;
import com.smartrent.report.entity.ReportRentalMetric;
import com.smartrent.report.repository.ReportCatalogMetricRepository;
import com.smartrent.report.repository.ReportRentalMetricRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.concurrent.atomic.AtomicLong;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class ReportService {

    private static final int MAX_RECENT_CATALOG_EVENTS = 20;
    private static final ZoneId SANTIAGO_ZONE = ZoneId.of("America/Santiago");
    private static final DateTimeFormatter SHORT_DATE_FMT = DateTimeFormatter.ofPattern("dd/MM");
    private static final String GENERIC_MACHINE = "Maquina_Generica";
    private static final Pattern MACHINE_NAME_PATTERN =
            Pattern.compile("\"machineName\"\\s*:\\s*\"([^\"]+)\"", Pattern.CASE_INSENSITIVE);
    private static final List<Map.Entry<String, List<String>>> MACHINE_KEYWORDS = List.of(
            Map.entry("Retroexcavadora", List.of("retroexcavadora", "\"machineid\":2")),
            Map.entry("Excavadora", List.of("excavadora", "\"machineid\":1", "\"rentalid\":1")),
            Map.entry("Grua", List.of("grua", "grúa", "\"machineid\":7", "\"machineid\":8")),
            Map.entry("Rodillo Compactador", List.of("rodillo", "\"machineid\":3")),
            Map.entry("Generador Industrial", List.of("generador", "\"machineid\":9", "\"machineid\":10")),
            Map.entry("Martillo Demoledor", List.of("demoledor", "\"machineid\":5"))
    );

    private final ReportRentalMetricRepository rentalMetricRepository;
    private final ReportCatalogMetricRepository catalogMetricRepository;

    // Respaldo en memoria usado únicamente cuando se instancia sin repositorios en tests unitarios
    private final Map<Long, ReportRentalMetric> inMemoryRentals = new ConcurrentHashMap<>();
    private final ConcurrentLinkedDeque<ReportCatalogMetric> inMemoryCatalogEvents = new ConcurrentLinkedDeque<>();
    private final AtomicLong syntheticRentalSeq = new AtomicLong(0L);
    private final AtomicLong syntheticCatalogSeq = new AtomicLong(0L);

    public ReportService() {
        this(null, null);
    }

    @Autowired
    public ReportService(
            @Autowired(required = false) ReportRentalMetricRepository rentalMetricRepository,
            @Autowired(required = false) ReportCatalogMetricRepository catalogMetricRepository) {
        this.rentalMetricRepository = rentalMetricRepository;
        this.catalogMetricRepository = catalogMetricRepository;
    }

    @Transactional
    public void recordRentalEvent(String message) {
        String machineName = extractMachineFromMessage(message);
        LocalDateTime now = LocalDateTime.now(SANTIAGO_ZONE);

        ReportRentalMetric metric = new ReportRentalMetric();
        metric.setRentalId(syntheticRentalSeq.decrementAndGet());
        metric.setMachineName(machineName);
        metric.setCurrentStatus("REGISTRADO");
        metric.setEventDate(now.toLocalDate());
        metric.setCreatedAt(now);
        metric.setUpdatedAt(now);

        saveRentalMetric(metric);
    }

    @Transactional
    public void recordRentalEvent(RentalEventDto event) {
        if (event == null || event.getRentalId() == null
                || event.getStatus() == null || event.getStatus().isBlank()) {
            throw new IllegalArgumentException("Evento de arriendo inválido para reportería: rentalId y status requeridos");
        }

        LocalDateTime now = LocalDateTime.now(SANTIAGO_ZONE);
        LocalDate eventDate = resolveEventDate(event.getOccurredAt(), event.getTimestamp(), now.toLocalDate());
        String machineName = resolveMachineName(event);
        String normalizedStatus = event.getStatus().trim().toUpperCase(Locale.ROOT);

        ReportRentalMetric metric = findRentalMetric(event.getRentalId());
        if (metric == null) {
            metric = new ReportRentalMetric();
            metric.setRentalId(event.getRentalId());
            metric.setMachineId(event.getMachineId());
            metric.setMachineName(machineName);
            metric.setUserId(event.getUserId());
            metric.setEventDate(eventDate);
            metric.setCreatedAt(now);
        } else {
            if (event.getMachineId() != null) {
                metric.setMachineId(event.getMachineId());
            }
            if (!GENERIC_MACHINE.equals(machineName) || metric.getMachineName() == null) {
                metric.setMachineName(machineName);
            }
            if (event.getUserId() != null && !event.getUserId().isBlank()) {
                metric.setUserId(event.getUserId());
            }
        }
        metric.setCurrentStatus(normalizedStatus);
        metric.setUpdatedAt(now);

        saveRentalMetric(metric);
    }

    @Transactional
    public void recordCatalogEvent(CatalogEventDto event) {
        if (event == null || event.getMachineId() == null
                || event.getEventType() == null || event.getEventType().isBlank()) {
            throw new IllegalArgumentException("Evento de catálogo inválido para reportería: machineId y eventType requeridos");
        }

        String normalizedType = event.getEventType().trim().toUpperCase(Locale.ROOT);
        boolean available = !"MACHINE_DELETED".equals(normalizedType) && Boolean.TRUE.equals(event.getAvailable());
        LocalDateTime occurredAt = resolveDateTime(event.getOccurredAt(), event.getTimestamp());

        ReportCatalogMetric entity = new ReportCatalogMetric();
        entity.setEventId(event.getEventId());
        entity.setEventType(normalizedType);
        entity.setMachineId(event.getMachineId());
        entity.setMachineName(event.getMachineName());
        entity.setSerialNumber(event.getSerialNumber());
        entity.setCategoryName(event.getCategoryName());
        entity.setDailyPrice(event.getDailyPrice());
        entity.setAvailable(available);
        entity.setSourceService(event.getSourceService());
        entity.setOccurredAt(occurredAt);

        if (catalogMetricRepository != null) {
            catalogMetricRepository.save(entity);
        } else {
            entity.setId(syntheticCatalogSeq.incrementAndGet());
            inMemoryCatalogEvents.addFirst(entity);
        }
    }

    public int getDailyRentals() {
        LocalDate today = LocalDate.now(SANTIAGO_ZONE);
        return (int) loadRentalMetricsSince(today).stream()
                .filter(m -> today.equals(m.getEventDate()))
                .count();
    }

    public List<Map.Entry<String, Integer>> getTopServices() {
        return getTopServices("last30d");
    }

    public List<Map.Entry<String, Integer>> getTopServices(String range) {
        List<ReportRentalMetric> metrics = loadRentalMetricsForRange(range);
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (ReportRentalMetric m : metrics) {
            String name = (m.getMachineName() != null && !m.getMachineName().isBlank())
                    ? m.getMachineName()
                    : GENERIC_MACHINE;
            counts.merge(name, 1, Integer::sum);
        }
        return counts.entrySet().stream()
                .sorted((e1, e2) -> e2.getValue().compareTo(e1.getValue()))
                .limit(5)
                .toList();
    }

    public Map<String, Integer> getRentalsByStatus() {
        return getRentalsByStatus("last30d");
    }

    public Map<String, Integer> getRentalsByStatus(String range) {
        List<ReportRentalMetric> metrics = loadRentalMetricsForRange(range);
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (ReportRentalMetric m : metrics) {
            String status = (m.getCurrentStatus() != null && !m.getCurrentStatus().isBlank())
                    ? m.getCurrentStatus()
                    : "DESCONOCIDO";
            counts.merge(status, 1, Integer::sum);
        }
        return Map.copyOf(counts);
    }

    public Map<String, Object> getKpiSummary(String range) {
        String normalizedRange = normalizeRange(range);
        LocalDate today = LocalDate.now(SANTIAGO_ZONE);
        int seriesDays = "last30d".equals(normalizedRange) ? 30 : 7;
        LocalDate seriesStart = today.minusDays(seriesDays - 1L);

        List<ReportRentalMetric> seriesMetrics = loadRentalMetricsSince(seriesStart);
        List<ReportRentalMetric> rangeMetrics = loadRentalMetricsForRange(normalizedRange);

        Map<LocalDate, Integer> perDate = new LinkedHashMap<>();
        for (int i = 0; i < seriesDays; i++) {
            perDate.put(seriesStart.plusDays(i), 0);
        }
        for (ReportRentalMetric m : seriesMetrics) {
            if (m.getEventDate() != null && perDate.containsKey(m.getEventDate())) {
                perDate.merge(m.getEventDate(), 1, Integer::sum);
            }
        }

        List<String> labels = new ArrayList<>(seriesDays);
        List<Integer> rentalsPerDay = new ArrayList<>(seriesDays);
        for (Map.Entry<LocalDate, Integer> entry : perDate.entrySet()) {
            labels.add("last30d".equals(normalizedRange)
                    ? entry.getKey().format(SHORT_DATE_FMT)
                    : spanishDayLabel(entry.getKey().getDayOfWeek()));
            rentalsPerDay.add(entry.getValue());
        }

        int todayCount = perDate.getOrDefault(today, 0);
        List<Map<String, Object>> topServicesList = getTopServices(normalizedRange).stream()
                .map(entry -> {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("name", entry.getKey());
                    item.put("count", entry.getValue());
                    return item;
                })
                .toList();

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("range", normalizedRange);
        response.put("dailyRentals", todayCount);
        response.put("totalRentals", rangeMetrics.size());
        response.put("rentalsPerDay", rentalsPerDay);
        response.put("labels", labels);
        response.put("rentalsByStatus", getRentalsByStatus(normalizedRange));
        response.put("topServices", topServicesList);
        response.put("catalogSummary", getCatalogActivitySummary());
        return response;
    }

    public Map<String, Object> getCatalogActivitySummary() {
        List<ReportCatalogMetric> allEvents;
        List<ReportCatalogMetric> recentEntities;
        if (catalogMetricRepository != null) {
            allEvents = catalogMetricRepository.findAll();
            recentEntities = catalogMetricRepository.findTop20ByOrderByOccurredAtDescIdDesc();
        } else {
            allEvents = new ArrayList<>(inMemoryCatalogEvents);
            recentEntities = allEvents.stream().limit(MAX_RECENT_CATALOG_EVENTS).toList();
        }

        Map<String, Integer> eventsByType = new LinkedHashMap<>();
        Map<Long, Boolean> latestAvailability = new LinkedHashMap<>();

        List<ReportCatalogMetric> chronological = new ArrayList<>(allEvents);
        chronological.sort(Comparator
                .comparing(ReportCatalogMetric::getOccurredAt, Comparator.nullsFirst(Comparator.naturalOrder()))
                .thenComparing(ReportCatalogMetric::getId, Comparator.nullsFirst(Comparator.naturalOrder())));

        for (ReportCatalogMetric ev : chronological) {
            if (ev.getEventType() != null) {
                eventsByType.merge(ev.getEventType(), 1, Integer::sum);
            }
            if (ev.getMachineId() != null) {
                boolean available = !"MACHINE_DELETED".equalsIgnoreCase(ev.getEventType())
                        && Boolean.TRUE.equals(ev.getAvailable());
                latestAvailability.put(ev.getMachineId(), available);
            }
        }

        long availableCount = latestAvailability.values().stream()
                .filter(Boolean.TRUE::equals)
                .count();

        List<CatalogEventDto> recentDtos = recentEntities.stream()
                .map(this::toCatalogEventDto)
                .toList();

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("totalEvents", allEvents.size());
        summary.put("eventsByType", Map.copyOf(eventsByType));
        summary.put("availableMachinesCount", availableCount);
        summary.put("trackedMachines", latestAvailability.size());
        summary.put("recentEvents", recentDtos);
        return summary;
    }

    private ReportRentalMetric findRentalMetric(Long rentalId) {
        if (rentalMetricRepository != null) {
            return rentalMetricRepository.findById(rentalId).orElse(null);
        }
        return inMemoryRentals.get(rentalId);
    }

    private void saveRentalMetric(ReportRentalMetric metric) {
        if (rentalMetricRepository != null) {
            rentalMetricRepository.save(metric);
        } else {
            inMemoryRentals.put(metric.getRentalId(), metric);
        }
    }

    private List<ReportRentalMetric> loadRentalMetricsForRange(String range) {
        String normalized = normalizeRange(range);
        LocalDate today = LocalDate.now(SANTIAGO_ZONE);
        LocalDate fromDate = switch (normalized) {
            case "last24h" -> today.minusDays(1);
            case "last30d" -> today.minusDays(29);
            default -> today.minusDays(6);
        };
        return loadRentalMetricsSince(fromDate);
    }

    private List<ReportRentalMetric> loadRentalMetricsSince(LocalDate fromDate) {
        if (rentalMetricRepository != null) {
            return rentalMetricRepository.findByEventDateGreaterThanEqual(fromDate);
        }
        return inMemoryRentals.values().stream()
                .filter(m -> m.getEventDate() != null && !m.getEventDate().isBefore(fromDate))
                .toList();
    }

    private CatalogEventDto toCatalogEventDto(ReportCatalogMetric entity) {
        long epochMs = entity.getOccurredAt() != null
                ? entity.getOccurredAt().atZone(SANTIAGO_ZONE).toInstant().toEpochMilli()
                : System.currentTimeMillis();
        String iso = entity.getOccurredAt() != null
                ? entity.getOccurredAt().atZone(SANTIAGO_ZONE).toInstant().toString()
                : Instant.now().toString();
        return new CatalogEventDto(
                entity.getEventId(),
                entity.getEventType(),
                entity.getMachineId(),
                entity.getMachineName(),
                entity.getSerialNumber(),
                entity.getCategoryName(),
                entity.getDailyPrice(),
                entity.getAvailable(),
                entity.getSourceService(),
                epochMs,
                iso
        );
    }

    private static String normalizeRange(String range) {
        if (range == null || range.isBlank()) {
            return "last7d";
        }
        String r = range.trim().toLowerCase(Locale.ROOT);
        if ("last24h".equals(r) || "24h".equals(r) || "today".equals(r)) {
            return "last24h";
        }
        if ("last30d".equals(r) || "30d".equals(r)) {
            return "last30d";
        }
        return "last7d";
    }

    private static String spanishDayLabel(DayOfWeek dayOfWeek) {
        return switch (dayOfWeek) {
            case MONDAY -> "Lun";
            case TUESDAY -> "Mar";
            case WEDNESDAY -> "Mié";
            case THURSDAY -> "Jue";
            case FRIDAY -> "Vie";
            case SATURDAY -> "Sáb";
            case SUNDAY -> "Dom";
        };
    }

    private static LocalDate resolveEventDate(String occurredAt, Long timestamp, LocalDate fallback) {
        LocalDateTime resolved = resolveDateTimeOrNull(occurredAt, timestamp);
        return resolved != null ? resolved.toLocalDate() : fallback;
    }

    private static LocalDateTime resolveDateTime(String occurredAt, Long timestamp) {
        LocalDateTime resolved = resolveDateTimeOrNull(occurredAt, timestamp);
        return resolved != null ? resolved : LocalDateTime.now(SANTIAGO_ZONE);
    }

    private static LocalDateTime resolveDateTimeOrNull(String occurredAt, Long timestamp) {
        if (occurredAt != null && !occurredAt.isBlank()) {
            try {
                return Instant.parse(occurredAt.trim()).atZone(SANTIAGO_ZONE).toLocalDateTime();
            } catch (Exception ignored) {
                // Fallback a timestamp o fecha actual
            }
        }
        if (timestamp != null && timestamp > 1_000_000_000_000L) {
            return Instant.ofEpochMilli(timestamp).atZone(SANTIAGO_ZONE).toLocalDateTime();
        }
        return null;
    }

    private String resolveMachineName(RentalEventDto event) {
        String explicit = event.getMachineName();
        if (explicit != null && !explicit.isBlank() && !GENERIC_MACHINE.equalsIgnoreCase(explicit.trim())) {
            return explicit.trim();
        }
        if (event.getMachineId() != null) {
            return switch (event.getMachineId().intValue()) {
                case 1 -> "Excavadora";
                case 2 -> "Retroexcavadora";
                case 3 -> "Rodillo Compactador";
                case 5 -> "Martillo Demoledor";
                case 7, 8 -> "Grua";
                case 9, 10 -> "Generador Industrial";
                default -> GENERIC_MACHINE;
            };
        }
        return GENERIC_MACHINE;
    }

    private String extractMachineFromMessage(String message) {
        if (message == null) {
            return GENERIC_MACHINE;
        }
        Matcher matcher = MACHINE_NAME_PATTERN.matcher(message);
        if (matcher.find()) {
            String explicitName = matcher.group(1).trim();
            if (!explicitName.isEmpty() && !GENERIC_MACHINE.equalsIgnoreCase(explicitName)) {
                return explicitName;
            }
        }

        String lower = message.toLowerCase(Locale.ROOT);
        for (Map.Entry<String, List<String>> entry : MACHINE_KEYWORDS) {
            if (entry.getValue().stream().anyMatch(lower::contains)) {
                return entry.getKey();
            }
        }
        return GENERIC_MACHINE;
    }
}
