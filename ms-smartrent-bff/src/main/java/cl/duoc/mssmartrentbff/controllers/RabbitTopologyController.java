package cl.duoc.mssmartrentbff.controllers;

import cl.duoc.mssmartrentbff.dto.RabbitBindingRequestDto;
import cl.duoc.mssmartrentbff.dto.RabbitExchangeRequestDto;
import cl.duoc.mssmartrentbff.dto.RabbitQueueRequestDto;
import cl.duoc.mssmartrentbff.services.RabbitAdminService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.HttpStatusCodeException;

import java.util.Map;
import java.util.function.Supplier;

@RestController
@PreAuthorize("hasAnyAuthority('ROLE_ADMIN', 'Administrador')")
public class RabbitTopologyController {

    private static final Logger log = LoggerFactory.getLogger(RabbitTopologyController.class);
    private static final String KEY_ERROR = "error";

    private final RabbitAdminService rabbitAdminService;

    public RabbitTopologyController(RabbitAdminService rabbitAdminService) {
        this.rabbitAdminService = rabbitAdminService;
    }

    @GetMapping({"/api/queues", "/v1/api/queues", "/v2/api/queues"})
    public ResponseEntity<Object> getQueues() {
        return executeRabbitCall(() -> ResponseEntity.ok(rabbitAdminService.listQueues()));
    }

    @PostMapping({"/api/queues", "/v1/api/queues", "/v2/api/queues"})
    public ResponseEntity<Object> createQueue(@Valid @RequestBody RabbitQueueRequestDto queue) {
        return executeRabbitCall(() -> ResponseEntity.status(HttpStatus.CREATED)
                .body(rabbitAdminService.createQueue(queue != null ? queue.toMap() : null)));
    }

    @DeleteMapping({"/api/queues/{name}", "/v1/api/queues/{name}", "/v2/api/queues/{name}"})
    public ResponseEntity<Object> deleteQueue(@PathVariable String name) {
        return executeRabbitCall(() -> {
            rabbitAdminService.deleteQueue(name);
            return ResponseEntity.noContent().build();
        });
    }

    @GetMapping({"/api/exchanges", "/v1/api/exchanges", "/v2/api/exchanges"})
    public ResponseEntity<Object> getExchanges(
            @RequestParam(defaultValue = "false") boolean includeInternal) {
        return executeRabbitCall(() -> ResponseEntity.ok(rabbitAdminService.listExchanges(includeInternal)));
    }

    @PostMapping({"/api/exchanges", "/v1/api/exchanges", "/v2/api/exchanges"})
    public ResponseEntity<Object> createExchange(@Valid @RequestBody RabbitExchangeRequestDto exchange) {
        return executeRabbitCall(() -> ResponseEntity.status(HttpStatus.CREATED)
                .body(rabbitAdminService.createExchange(exchange != null ? exchange.toMap() : null)));
    }

    @DeleteMapping({"/api/exchanges/{name}", "/v1/api/exchanges/{name}", "/v2/api/exchanges/{name}"})
    public ResponseEntity<Object> deleteExchange(@PathVariable String name) {
        return executeRabbitCall(() -> {
            rabbitAdminService.deleteExchange(name);
            return ResponseEntity.noContent().build();
        });
    }

    @GetMapping({"/api/bindings", "/v1/api/bindings", "/v2/api/bindings"})
    public ResponseEntity<Object> getBindings() {
        return executeRabbitCall(() -> ResponseEntity.ok(rabbitAdminService.listBindings()));
    }

    @PostMapping({"/api/bindings", "/v1/api/bindings", "/v2/api/bindings"})
    public ResponseEntity<Object> createBinding(@Valid @RequestBody RabbitBindingRequestDto binding) {
        return executeRabbitCall(() -> ResponseEntity.status(HttpStatus.CREATED)
                .body(rabbitAdminService.createBinding(binding != null ? binding.toMap() : null)));
    }

    @DeleteMapping({"/api/bindings", "/v1/api/bindings", "/v2/api/bindings"})
    public ResponseEntity<Object> deleteBinding(@Valid @RequestBody(required = false) RabbitBindingRequestDto binding) {
        return executeRabbitCall(() -> {
            rabbitAdminService.deleteBinding(binding != null ? binding.toMap() : null);
            return ResponseEntity.noContent().build();
        });
    }

    private ResponseEntity<Object> executeRabbitCall(Supplier<ResponseEntity<Object>> action) {
        try {
            return action.get();
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of(KEY_ERROR, ex.getMessage()));
        } catch (HttpStatusCodeException ex) {
            log.warn("RabbitMQ Management API devolvió {}: {}", ex.getStatusCode(), ex.getMessage());
            return ResponseEntity.status(ex.getStatusCode())
                    .body(Map.of(KEY_ERROR, "Error desde RabbitMQ Management API (" + ex.getStatusCode().value() + ")"));
        } catch (Exception ex) {
            log.error("No se pudo conectar con RabbitMQ Management API: {}", ex.getMessage());
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(Map.of(KEY_ERROR, "RabbitMQ Management API no disponible: " + ex.getMessage()));
        }
    }
}
