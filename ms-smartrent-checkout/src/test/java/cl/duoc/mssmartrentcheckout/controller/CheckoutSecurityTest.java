package cl.duoc.mssmartrentcheckout.controller;

import cl.duoc.mssmartrentcheckout.config.SecurityConfig;
import cl.duoc.mssmartrentcheckout.dto.CheckoutRequest;
import cl.duoc.mssmartrentcheckout.model.Order;
import cl.duoc.mssmartrentcheckout.service.CheckoutService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = CheckoutController.class)
@Import({CheckoutController.class, SecurityConfig.class})
class CheckoutSecurityTest {

    @SpringBootConfiguration
    static class TestConfig {
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtAuthenticationConverter jwtAuthenticationConverter;

    @MockBean
    private CheckoutService checkoutService;

    @MockBean
    private JwtDecoder jwtDecoder;

    private RequestPostProcessor jwtWithRole(String role) {
        Jwt token = Jwt.withTokenValue("test-token")
                .header("alg", "none")
                .subject("sub-1")
                .claim("oid", "oid-1")
                .claim("roles", List.of(role))
                .build();
        var auth = jwtAuthenticationConverter.convert(token);
        return jwt().jwt(token).authorities(auth != null ? auth.getAuthorities() : List.of());
    }

    @Test
    void processCheckout_Unauthenticated_ShouldReturn401() throws Exception {
        mockMvc.perform(post("/api/checkout/process")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"type\":\"EXPRESS\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void processCheckout_AsAuditor_ShouldReturn403() throws Exception {
        mockMvc.perform(post("/api/checkout/process")
                        .with(jwtWithRole("Auditor"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"type\":\"EXPRESS\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void processCheckout_AsArrendatario_ShouldReturn200() throws Exception {
        Order saved = new Order();
        saved.setId(42L);
        saved.setStatus("PENDING");
        when(checkoutService.processCheckout(anyString(), any(CheckoutRequest.class))).thenReturn(saved);

        mockMvc.perform(post("/api/checkout/process")
                        .with(jwtWithRole("Arrendatario"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"type\":\"EXPRESS\",\"items\":[{\"machineId\":1,\"machineName\":\"Cat\",\"dailyPrice\":100000}]}"))
                .andExpect(status().isOk());
    }

    @Test
    void getMyOrders_AsArrendatario_ShouldReturn200() throws Exception {
        when(checkoutService.getOrdersByUser("oid-1")).thenReturn(List.of());

        mockMvc.perform(get("/api/checkout/orders")
                        .with(jwtWithRole("Arrendatario")))
                .andExpect(status().isOk());
    }
}
