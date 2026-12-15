package com.smartrent.report.controller;

import com.smartrent.report.config.SecurityConfig;
import com.smartrent.report.service.ReportService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = ReportController.class)
@Import({ReportController.class, SecurityConfig.class})
class ReportSecurityTest {

    @SpringBootConfiguration
    static class TestConfig {
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtAuthenticationConverter jwtAuthenticationConverter;

    @MockBean
    private ReportService reportService;

    @MockBean
    private JwtDecoder jwtDecoder;

    private RequestPostProcessor jwtWithRole(String role) {
        Jwt token = Jwt.withTokenValue("test-token")
                .header("alg", "none")
                .subject("sub-" + role)
                .claim("roles", List.of(role))
                .build();
        var auth = jwtAuthenticationConverter.convert(token);
        return jwt().jwt(token).authorities(auth != null ? auth.getAuthorities() : List.of());
    }

    @Test
    void getKpis_Unauthenticated_ShouldReturn401() throws Exception {
        mockMvc.perform(get("/api/reports/kpis"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void getKpis_AsArrendatario_ShouldReturn403() throws Exception {
        mockMvc.perform(get("/api/reports/kpis")
                        .with(jwtWithRole("Arrendatario")))
                .andExpect(status().isForbidden());
    }

    @Test
    void getKpis_AsAdmin_ShouldReturn200() throws Exception {
        when(reportService.getKpiSummary(anyString())).thenReturn(Map.of("dailyRentals", 2));

        mockMvc.perform(get("/api/reports/kpis")
                        .with(jwtWithRole("Administrador")))
                .andExpect(status().isOk());
    }

    @Test
    void getTopServices_AsAuditor_ShouldReturn200() throws Exception {
        when(reportService.getTopServices(anyString())).thenReturn(List.of());

        mockMvc.perform(get("/api/reports/top-services")
                        .with(jwtWithRole("Auditor")))
                .andExpect(status().isOk());
    }
}
