package com.wepick.gateway;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.reactive.CorsWebFilter;
import org.springframework.web.cors.reactive.UrlBasedCorsConfigurationSource;
import java.util.Arrays;
import java.util.List;

@Configuration
class GatewayRoutes {
    static class OrderedCorsFilter extends CorsWebFilter implements org.springframework.core.Ordered {
        OrderedCorsFilter(UrlBasedCorsConfigurationSource source){super(source);}
        @Override public int getOrder(){return -100;}
    }
    @Bean
    RouteLocator routes(RouteLocatorBuilder builder,
        @Value("${wepick.user.url}") String users,
        @Value("${wepick.booking.url}") String bookings,
        @Value("${wepick.driver.url}") String drivers,
        @Value("${wepick.tracking.url}") String tracking,
        @Value("${wepick.tracking.ws-url}") String websocket) {
        return builder.routes()
            .route("users", r -> r.path("/api/users", "/api/users/**").uri(users))
            .route("bookings", r -> r.path("/api/bookings", "/api/bookings/**").uri(bookings))
            .route("drivers", r -> r.path("/api/drivers", "/api/drivers/**").uri(drivers))
            .route("tracking", r -> r.path("/api/tracking", "/api/tracking/**").uri(tracking))
            .route("tracking-websocket", r -> r.path("/ws/tracking").uri(websocket))
            .build();
    }

    @Bean
    @org.springframework.core.annotation.Order(-100)
    CorsWebFilter cors(@Value("${wepick.cors.origins}") String origins) {
        var cors = new CorsConfiguration();
        cors.setAllowedOrigins(Arrays.stream(origins.split(",")).map(String::strip).toList());
        cors.setAllowedMethods(List.of("GET", "POST", "PATCH", "OPTIONS"));
        cors.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        cors.setExposedHeaders(List.of("Location"));
        cors.setMaxAge(3600L);
        var source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", cors);
        source.registerCorsConfiguration("/actuator/**", cors);
        return new OrderedCorsFilter(source);
    }
}
