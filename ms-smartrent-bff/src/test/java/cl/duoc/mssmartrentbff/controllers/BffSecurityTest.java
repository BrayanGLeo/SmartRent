package cl.duoc.mssmartrentbff.controllers;

import cl.duoc.mssmartrentbff.config.SecurityConfig;
import cl.duoc.mssmartrentbff.services.AzureGraphService;
import cl.duoc.mssmartrentbff.services.KafkaAdminService;
import cl.duoc.mssmartrentbff.services.RabbitAdminService;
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
import java.util.Map;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {AdminUserController.class, RabbitTopologyController.class, KafkaAdminController.class})
@Import({
        AdminUserController.class,
        RabbitTopologyController.class,
        KafkaAdminController.class,
        GlobalValidationExceptionHandler.class,
        SecurityConfig.class
})
class BffSecurityTest {

    @SpringBootConfiguration
    static class TestConfig {
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtAuthenticationConverter jwtAuthenticationConverter;

    @MockBean
    private AzureGraphService azureGraphService;

    @MockBean
    private RabbitAdminService rabbitAdminService;

    @MockBean
    private KafkaAdminService kafkaAdminService;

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
    void adminEndpoints_Unauthenticated_ShouldReturn401() throws Exception {
        mockMvc.perform(get("/v2/api/users")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/v2/api/queues")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/v2/api/kafka/cluster")).andExpect(status().isUnauthorized());
    }

    @Test
    void adminEndpoints_AsNonAdminRoles_ShouldReturn403() throws Exception {
        mockMvc.perform(get("/v2/api/users").with(jwtWithRole("Arrendatario")))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/v2/api/queues").with(jwtWithRole("JefeBodega")))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/v2/api/kafka/cluster").with(jwtWithRole("Auditor")))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminEndpoints_AsAdmin_ShouldReturn200() throws Exception {
        when(azureGraphService.getAllTenantUsers()).thenReturn(List.of());
        when(rabbitAdminService.listQueues()).thenReturn(List.of());
        when(kafkaAdminService.getClusterInfo()).thenReturn(Map.of("clusterId", "test-cluster"));

        mockMvc.perform(get("/v2/api/users").with(jwtWithRole("Administrador")))
                .andExpect(status().isOk());
        mockMvc.perform(get("/v2/api/queues").with(jwtWithRole("Administrador")))
                .andExpect(status().isOk());
        mockMvc.perform(get("/v2/api/kafka/cluster").with(jwtWithRole("Administrador")))
                .andExpect(status().isOk());
    }

    @Test
    void rabbitAndKafkaCreate_WithInvalidDto_ShouldReturn400() throws Exception {
        mockMvc.perform(post("/v2/api/queues")
                        .with(jwtWithRole("Administrador"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"cola invalida!\"}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/v2/api/exchanges")
                        .with(jwtWithRole("Administrador"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"x.valid\",\"type\":\"unknown\"}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/v2/api/kafka/topics")
                        .with(jwtWithRole("Administrador"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\",\"partitions\":0}"))
                .andExpect(status().isBadRequest());
    }
}
