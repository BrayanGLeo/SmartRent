package cl.duoc.mssmartrentcheckout.controller;

import cl.duoc.mssmartrentcheckout.dto.CheckoutRequest;
import cl.duoc.mssmartrentcheckout.model.Order;
import cl.duoc.mssmartrentcheckout.service.CheckoutService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@SuppressWarnings("java:S5122")
@CrossOrigin(origins = "*", allowedHeaders = "*")
@RestController
@RequestMapping("/api/checkout")
public class CheckoutController {

    private static final String CHECKOUT_ROLES =
            "hasAnyAuthority('ROLE_ARRENDATARIO', 'Arrendatario', 'Cliente', 'ROLE_ADMIN', 'Administrador')";

    private final CheckoutService checkoutService;

    public CheckoutController(CheckoutService checkoutService) {
        this.checkoutService = checkoutService;
    }

    @GetMapping("/orders")
    @PreAuthorize(CHECKOUT_ROLES)
    public ResponseEntity<List<Order>> getMyOrders(@AuthenticationPrincipal Jwt jwt) {
        String userId = extractUserId(jwt);
        return ResponseEntity.ok(checkoutService.getOrdersByUser(userId));
    }

    @PostMapping("/process")
    @PreAuthorize(CHECKOUT_ROLES)
    public ResponseEntity<Map<String, Object>> processCheckout(
            @AuthenticationPrincipal Jwt jwt,
            @RequestBody CheckoutRequest request) {

        String userId = extractUserId(jwt);

        try {
            Order order = checkoutService.processCheckout(userId, request);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("orderId", order.getId());
            boolean isQuote = request != null && "QUOTE".equalsIgnoreCase(request.getType());
            response.put("message", isQuote
                    ? "Cotización enviada exitosamente"
                    : "Arriendo procesado exitosamente");
            response.put("status", order.getStatus());

            return ResponseEntity.ok(response);

        } catch (IllegalArgumentException e) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(error);
        }
    }

    private String extractUserId(Jwt jwt) {
        if (jwt == null) {
            return "anonymous";
        }
        String oid = jwt.getClaimAsString("oid");
        if (oid != null && !oid.isBlank()) {
            return oid;
        }
        String sub = jwt.getSubject();
        return sub != null && !sub.isBlank() ? sub : "anonymous";
    }
}
