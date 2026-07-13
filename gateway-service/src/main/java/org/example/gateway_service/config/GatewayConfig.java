package org.example.gateway_service.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.server.mvc.filter.BeforeFilterFunctions;
import org.springframework.cloud.gateway.server.mvc.handler.GatewayRouterFunctions;
import org.springframework.cloud.gateway.server.mvc.handler.HandlerFunctions;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.function.RouterFunction;
import org.springframework.web.servlet.function.ServerResponse;

import static org.springframework.cloud.gateway.server.mvc.predicate.GatewayRequestPredicates.path;

@Configuration
public class GatewayConfig {

    // Defaults keep local (non-docker) development working exactly as before.
    // In Kubernetes these are overridden by env vars SERVICES_CATALOG_URI / SERVICES_SFA_BACKEND_URI
    // (Spring relaxed binding maps those env vars to services.catalog-uri / services.sfa-backend-uri).
    @Value("${services.catalog-uri:http://localhost:8082}")
    private String catalogServiceUri;

    @Value("${services.sfa-backend-uri:http://localhost:8081}")
    private String sfaBackendUri;

    @Bean
    public RouterFunction<ServerResponse> catalogServiceRoute() {
        return GatewayRouterFunctions.route("catalog-service")
                .route(path("/api/catalog/**"), HandlerFunctions.http())
                .before(BeforeFilterFunctions.uri(catalogServiceUri))
                .build();
    }

    @Bean
    public RouterFunction<ServerResponse> sfaBackendRoute() {
        return GatewayRouterFunctions.route("sfa-backend")
                .route(path("/api/**"), HandlerFunctions.http())
                .before(BeforeFilterFunctions.uri(sfaBackendUri))
                .build();
    }
}
