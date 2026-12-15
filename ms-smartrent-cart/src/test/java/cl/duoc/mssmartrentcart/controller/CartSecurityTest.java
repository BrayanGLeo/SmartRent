package cl.duoc.mssmartrentcart.controller;

import cl.duoc.mssmartrentcart.config.SecurityConfig;
import cl.duoc.mssmartrentcart.model.Cart;
import cl.duoc.mssmartrentcart.service.CartService;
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

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = CartController.class)
@Import({CartController.class, SecurityConfig.class})
class CartSecurityTest {

    @SpringBootConfiguration
    static class TestConfig {
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtAuthenticationConverter jwtAuthenticationConverter;

    @MockBean
    private CartService cartService;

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
    void getCart_Unauthenticated_ShouldReturn401() throws Exception {
        mockMvc.perform(get("/api/cart"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void getCart_AsAuditor_ShouldReturn403() throws Exception {
        mockMvc.perform(get("/api/cart")
                        .with(jwtWithRole("Auditor")))
                .andExpect(status().isForbidden());
    }

    @Test
    void getCart_AsJefeBodega_ShouldReturn403() throws Exception {
        mockMvc.perform(get("/api/cart")
                        .with(jwtWithRole("JefeBodega")))
                .andExpect(status().isForbidden());
    }

    @Test
    void getCart_AsArrendatario_ShouldReturn200() throws Exception {
        when(cartService.getCart(anyString())).thenReturn(new Cart("oid-1"));

        mockMvc.perform(get("/api/cart")
                        .with(jwtWithRole("Arrendatario")))
                .andExpect(status().isOk());
    }
}
