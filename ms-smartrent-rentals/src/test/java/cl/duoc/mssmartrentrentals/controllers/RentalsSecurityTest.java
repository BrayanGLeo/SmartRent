package cl.duoc.mssmartrentrentals.controllers;

import cl.duoc.mssmartrentrentals.config.SecurityConfig;
import cl.duoc.mssmartrentrentals.entities.Rental;
import cl.duoc.mssmartrentrentals.entities.RentalStatus;
import cl.duoc.mssmartrentrentals.services.RentalService;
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

import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = RentalsController.class)
@Import({RentalsController.class, SecurityConfig.class})
class RentalsSecurityTest {

    @SpringBootConfiguration
    static class TestConfig {
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtAuthenticationConverter jwtAuthenticationConverter;

    @MockBean
    private RentalService rentalService;

    @MockBean
    private JwtDecoder jwtDecoder;

    private RequestPostProcessor jwtWithRole(String role, String email) {
        Jwt token = Jwt.withTokenValue("test-token")
                .header("alg", "none")
                .subject("sub-" + email)
                .claim("oid", "oid-" + email)
                .claim("email", email)
                .claim("roles", List.of(role))
                .build();
        var auth = jwtAuthenticationConverter.convert(token);
        return jwt().jwt(token).authorities(auth != null ? auth.getAuthorities() : List.of());
    }

    @Test
    void getRentals_Unauthenticated_ShouldReturn401() throws Exception {
        mockMvc.perform(get("/api/rentals"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void getRentals_AsAuditor_ShouldReturn403() throws Exception {
        mockMvc.perform(get("/api/rentals")
                        .with(jwtWithRole("Auditor", "auditor@smartrent.cl")))
                .andExpect(status().isForbidden());
    }

    @Test
    void getRentals_AsArrendatario_ShouldReturn200() throws Exception {
        when(rentalService.getAllRentals()).thenReturn(List.of());

        mockMvc.perform(get("/api/rentals")
                        .with(jwtWithRole("Arrendatario", "cliente@smartrent.cl")))
                .andExpect(status().isOk());
    }

    @Test
    void updateStatus_AsArrendatario_ShouldReturn403() throws Exception {
        mockMvc.perform(put("/api/rentals/1/status")
                        .with(jwtWithRole("Arrendatario", "cliente@smartrent.cl"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"APROBADO\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void updateStatus_AsJefeBodega_ShouldReturn200() throws Exception {
        Rental rental = new Rental();
        rental.setId(1L);
        rental.setMachineId(10L);
        rental.setUserId("cliente@smartrent.cl");
        rental.setStartDate(LocalDate.now());
        rental.setEndDate(LocalDate.now().plusDays(3));
        rental.setStatus(RentalStatus.APROBADO);

        when(rentalService.changeRentalStatus(eq(1L), eq(RentalStatus.APROBADO), any()))
                .thenReturn(rental);

        mockMvc.perform(put("/api/rentals/1/status")
                        .with(jwtWithRole("JefeBodega", "bodega@smartrent.cl"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"APROBADO\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void getMyRentals_AsArrendatarioForOtherUser_ShouldReturn403() throws Exception {
        mockMvc.perform(get("/api/rentals/my-rentals")
                        .param("userId", "otra-persona@smartrent.cl")
                        .with(jwtWithRole("Arrendatario", "cliente@smartrent.cl")))
                .andExpect(status().isForbidden());
    }
}
