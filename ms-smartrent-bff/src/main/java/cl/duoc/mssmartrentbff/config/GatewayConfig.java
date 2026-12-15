package cl.duoc.mssmartrentbff.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.function.RouterFunction;
import org.springframework.web.servlet.function.ServerResponse;

import static org.springframework.cloud.gateway.server.mvc.filter.AfterFilterFunctions.removeResponseHeader;
import static org.springframework.cloud.gateway.server.mvc.filter.BeforeFilterFunctions.stripPrefix;
import static org.springframework.cloud.gateway.server.mvc.handler.GatewayRouterFunctions.route;
import static org.springframework.cloud.gateway.server.mvc.handler.HandlerFunctions.http;
import static org.springframework.web.servlet.function.RequestPredicates.path;

@Configuration
@SuppressWarnings("null")
public class GatewayConfig {

    private static final String ALLOW_ORIGIN = "Access-Control-Allow-Origin";

    @Value("${smartrent.gateway.catalog-url:http://smartrent-catalog:8081}")
    private String catalogUrl = "http://smartrent-catalog:8081";

    @Value("${smartrent.gateway.rentals-url:http://smartrent-rentals:8082}")
    private String rentalsUrl = "http://smartrent-rentals:8082";

    @Value("${smartrent.gateway.report-url:http://smartrent-report:8083}")
    private String reportUrl = "http://smartrent-report:8083";

    @Value("${smartrent.gateway.audit-url:http://smartrent-audit:8084}")
    private String auditUrl = "http://smartrent-audit:8084";

    @Value("${smartrent.gateway.cart-url:http://smartrent-cart:8085}")
    private String cartUrl = "http://smartrent-cart:8085";

    @Value("${smartrent.gateway.checkout-url:http://smartrent-checkout:8086}")
    private String checkoutUrl = "http://smartrent-checkout:8086";

    private RouterFunction<ServerResponse> buildVersionedRoute(String idPrefix, String apiSegment, String targetUrl) {
        return route(idPrefix + "_route")
                .route(path("/api/" + apiSegment + "/**"), http(targetUrl))
                .after(removeResponseHeader(ALLOW_ORIGIN))
                .build()
                .and(route(idPrefix + "_route_v1")
                        .route(path("/v1/api/" + apiSegment + "/**"), http(targetUrl))
                        .before(stripPrefix(1))
                        .after(removeResponseHeader(ALLOW_ORIGIN))
                        .build())
                .and(route(idPrefix + "_route_v2")
                        .route(path("/v2/api/" + apiSegment + "/**"), http(targetUrl))
                        .before(stripPrefix(1))
                        .after(removeResponseHeader(ALLOW_ORIGIN))
                        .build());
    }

    @Bean
    public RouterFunction<ServerResponse> catalogRoute() {
        return buildVersionedRoute("catalog", "catalog", catalogUrl);
    }

    @Bean
    public RouterFunction<ServerResponse> rentalsRoute() {
        return buildVersionedRoute("rentals", "rentals", rentalsUrl);
    }

    @Bean
    public RouterFunction<ServerResponse> reportsRoute() {
        return buildVersionedRoute("reports", "reports", reportUrl);
    }

    @Bean
    public RouterFunction<ServerResponse> auditRoute() {
        return buildVersionedRoute("audit", "audit", auditUrl);
    }

    @Bean
    public RouterFunction<ServerResponse> cartRoute() {
        return buildVersionedRoute("cart", "cart", cartUrl);
    }

    @Bean
    public RouterFunction<ServerResponse> checkoutRoute() {
        return buildVersionedRoute("checkout", "checkout", checkoutUrl);
    }
}
