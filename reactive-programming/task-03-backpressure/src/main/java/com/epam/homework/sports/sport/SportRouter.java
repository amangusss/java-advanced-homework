package com.epam.homework.sports.sport;

import static org.springframework.web.reactive.function.server.RouterFunctions.route;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.server.RouterFunction;
import org.springframework.web.reactive.function.server.ServerResponse;

@Configuration(proxyBeanMethods = false)
public class SportRouter {

    @Bean
    public RouterFunction<ServerResponse> sportRoutes(SportHandler handler) {
        return route()
                .path("/api/v1/sport", builder -> builder
                        .POST("/{sportName}", handler::create)
                        .GET(handler::search))
                .build();
    }
}
