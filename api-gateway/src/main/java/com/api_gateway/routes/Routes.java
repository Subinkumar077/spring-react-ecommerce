package com.api_gateway.routes;

import org.springframework.cloud.gateway.server.mvc.filter.CircuitBreakerFilterFunctions;
import org.springframework.cloud.gateway.server.mvc.filter.BeforeFilterFunctions;
import org.springframework.cloud.gateway.server.mvc.handler.HandlerFunctions;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.web.servlet.function.RequestPredicates;
import org.springframework.web.servlet.function.RouterFunction;
import org.springframework.web.servlet.function.ServerResponse;

import java.net.URI;

import static org.springframework.cloud.gateway.server.mvc.handler.GatewayRouterFunctions.route;

@Configuration
public class Routes {

    // Product Service
    @Bean
    public RouterFunction<ServerResponse> productService() {
        return route("product_service")
                .route(RequestPredicates.path("/api/product"),
                        HandlerFunctions.http())
                .filter(CircuitBreakerFilterFunctions.circuitBreaker(
                        "productServiceCircuitBreaker",
                        URI.create("forward:/fallbackRoute")))
                .before(BeforeFilterFunctions.uri("http://localhost:8080"))
                .build();
    }

    @Bean
    public RouterFunction<ServerResponse> productBySkuService() {
        return route("product_by_sku_service")
                .route(RequestPredicates.path("/api/product/*"), HandlerFunctions.http())
                .filter(CircuitBreakerFilterFunctions.circuitBreaker("productServiceCircuitBreaker", URI.create("forward:/fallbackRoute")))
                .before(BeforeFilterFunctions.uri("http://localhost:8080"))
                .build();
    }

    // Product Service Swagger
    @Bean
    public RouterFunction<ServerResponse> productServiceSwaggerRoute() {
        return route("product_service_swagger")
                .route(RequestPredicates.path("/aggregate/product-service/v3/api-docs"),
                        HandlerFunctions.http())
                .filter(CircuitBreakerFilterFunctions.circuitBreaker(
                        "productSwaggerCircuitBreaker",
                        URI.create("forward:/fallbackRoute")))
                .before(BeforeFilterFunctions.uri("http://localhost:8080"))
                .before(BeforeFilterFunctions.setPath("/api-docs"))
                .build();
    }

    // Order Service
    @Bean
    public RouterFunction<ServerResponse> orderService() {
        return route("order_service")
                .route(RequestPredicates.path("/api/order"),
                        HandlerFunctions.http())
                .filter(CircuitBreakerFilterFunctions.circuitBreaker(
                        "orderServiceCircuitBreaker",
                        URI.create("forward:/fallbackRoute")))
                .before(BeforeFilterFunctions.uri("http://localhost:8081"))
                .build();
    }

    // Order Service Swagger
    @Bean
    public RouterFunction<ServerResponse> orderServiceSwaggerRoute() {
        return route("order_service_swagger")
                .route(RequestPredicates.path("/aggregate/order-service/v3/api-docs"),
                        HandlerFunctions.http())
                .filter(CircuitBreakerFilterFunctions.circuitBreaker(
                        "orderSwaggerCircuitBreaker",
                        URI.create("forward:/fallbackRoute")))
                .before(BeforeFilterFunctions.uri("http://localhost:8081"))
                .before(BeforeFilterFunctions.setPath("/api-docs"))
                .build();
    }

    // Inventory Service
    @Bean
    public RouterFunction<ServerResponse> inventoryService() {
        return route("inventory_service")
                .route(RequestPredicates.path("/api/inventory").or(RequestPredicates.path("/api/inventory/**")),
                        HandlerFunctions.http())
                .filter(CircuitBreakerFilterFunctions.circuitBreaker(
                        "inventoryServiceCircuitBreaker",
                        URI.create("forward:/fallbackRoute")))
                .before(BeforeFilterFunctions.uri("http://localhost:8082"))
                .build();
    }

    // Inventory Service Swagger
    @Bean
    public RouterFunction<ServerResponse> inventoryServiceSwaggerRoute() {
        return route("inventory_service_swagger")
                .route(RequestPredicates.path("/aggregate/inventory-service/v3/api-docs"),
                        HandlerFunctions.http())
                .filter(CircuitBreakerFilterFunctions.circuitBreaker(
                        "inventorySwaggerCircuitBreaker",
                        URI.create("forward:/fallbackRoute")))
                .before(BeforeFilterFunctions.uri("http://localhost:8082"))
                .before(BeforeFilterFunctions.setPath("/api-docs"))
                .build();
    }

    // Common Fallback Route
    @Bean
    public RouterFunction<ServerResponse> fallbackRoute() {
        return route("fallbackRoute")
                .route(RequestPredicates.path("/fallbackRoute"),
                        request -> ServerResponse
                                .status(HttpStatus.SERVICE_UNAVAILABLE)
                                .body("Service Unavailable, please try again later."))
                .build();
    }
}
