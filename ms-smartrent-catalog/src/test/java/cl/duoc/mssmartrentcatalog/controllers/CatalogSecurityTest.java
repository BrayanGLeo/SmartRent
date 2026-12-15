package cl.duoc.mssmartrentcatalog.controllers;

import cl.duoc.mssmartrentcatalog.config.SecurityConfig;
import cl.duoc.mssmartrentcatalog.entities.Machine;
import cl.duoc.mssmartrentcatalog.services.CatalogService;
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
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = CatalogController.class)
@Import({CatalogController.class, SecurityConfig.class})
class CatalogSecurityTest {

    @SpringBootConfiguration
    static class TestConfig {
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtAuthenticationConverter jwtAuthenticationConverter;

    @MockBean
    private CatalogService catalogService;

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
    void getCatalog_Anonymous_ShouldReturn200() throws Exception {
        when(catalogService.getAllAvailableMachines()).thenReturn(List.of());

        mockMvc.perform(get("/api/catalog/services"))
                .andExpect(status().isOk());
    }

    @Test
    void getCatalog_AsAdmin_ShouldReturn403() throws Exception {
        mockMvc.perform(get("/api/catalog/services")
                        .with(jwtWithRole("Administrador")))
                .andExpect(status().isForbidden());
    }

    @Test
    void getAllCatalog_AsArrendatario_ShouldReturn403() throws Exception {
        mockMvc.perform(get("/api/catalog/services/all")
                        .with(jwtWithRole("Arrendatario")))
                .andExpect(status().isForbidden());
    }

    @Test
    void getAllCatalog_AsJefeBodega_ShouldReturn200() throws Exception {
        when(catalogService.getAllMachines()).thenReturn(List.of());

        mockMvc.perform(get("/api/catalog/services/all")
                        .with(jwtWithRole("JefeBodega")))
                .andExpect(status().isOk());
    }

    @Test
    void createMachine_AsArrendatario_ShouldReturn403() throws Exception {
        mockMvc.perform(post("/api/catalog/services")
                        .with(jwtWithRole("Arrendatario"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Excavadora\",\"dailyPrice\":120000}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void createMachine_AsAdmin_ShouldReturn200() throws Exception {
        Machine saved = new Machine();
        saved.setId(1L);
        saved.setName("Excavadora");
        when(catalogService.createMachine(any(Machine.class))).thenReturn(saved);

        mockMvc.perform(post("/api/catalog/services")
                        .with(jwtWithRole("Administrador"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Excavadora\",\"dailyPrice\":120000}"))
                .andExpect(status().isOk());
    }
}
