package com.smartrent.audit.controller;

import com.smartrent.audit.config.SecurityConfig;
import com.smartrent.audit.repository.AuditTimelineRepository;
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

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = AuditController.class)
@Import({AuditController.class, SecurityConfig.class})
class AuditSecurityTest {

    @SpringBootConfiguration
    static class TestConfig {
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtAuthenticationConverter jwtAuthenticationConverter;

    @MockBean
    private AuditTimelineRepository auditTimelineRepository;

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
    void getAuditEvents_Unauthenticated_ShouldReturn401() throws Exception {
        mockMvc.perform(get("/api/audit/events"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void getAuditEvents_AsArrendatario_ShouldReturn403() throws Exception {
        mockMvc.perform(get("/api/audit/events")
                        .with(jwtWithRole("Arrendatario")))
                .andExpect(status().isForbidden());
    }

    @Test
    void getAuditEvents_AsJefeBodega_ShouldReturn403() throws Exception {
        mockMvc.perform(get("/api/audit/events")
                        .with(jwtWithRole("JefeBodega")))
                .andExpect(status().isForbidden());
    }

    @Test
    void getAuditEvents_AsAuditor_ShouldReturn200() throws Exception {
        when(auditTimelineRepository.findAllByOrderByTimestampDesc()).thenReturn(List.of());

        mockMvc.perform(get("/api/audit/events")
                        .with(jwtWithRole("Auditor")))
                .andExpect(status().isOk());
    }

    @Test
    void getAuditEvents_AsAdmin_ShouldReturn200() throws Exception {
        when(auditTimelineRepository.findAllByOrderByTimestampDesc()).thenReturn(List.of());

        mockMvc.perform(get("/api/audit/events")
                        .with(jwtWithRole("Administrador")))
                .andExpect(status().isOk());
    }
}
