package com.seatlock.gateway.filter;

import com.seatlock.gateway.config.SeatLockGatewayProperties;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

@Component
public class AccessFilter implements GlobalFilter, Ordered {

    private static final String ADMIN_PREFIX = "/api/v1/admin/";

    private final byte[] adminKey;

    public AccessFilter(SeatLockGatewayProperties properties) {
        this.adminKey = properties.adminKey().getBytes(StandardCharsets.UTF_8);
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String path = exchange.getRequest().getPath().value();

        if (path.startsWith(ADMIN_PREFIX)) {
            String key = exchange.getRequest().getHeaders().getFirst("X-Admin-Key");
            if (key == null || !MessageDigest.isEqual(key.getBytes(StandardCharsets.UTF_8), adminKey)) {
                return ProblemResponses.write(exchange, HttpStatus.FORBIDDEN, "ADMIN_KEY_REQUIRED",
                        "A valid X-Admin-Key header is required for admin endpoints");
            }
            return chain.filter(exchange);
        }

        String userId = exchange.getRequest().getHeaders().getFirst("X-User-Id");
        if (userId == null || userId.isBlank() || userId.length() > 64) {
            return ProblemResponses.write(exchange, HttpStatus.UNAUTHORIZED, "USER_ID_REQUIRED",
                    "An X-User-Id header (1 to 64 characters) is required");
        }
        return chain.filter(exchange);
    }

    @Override
    public int getOrder() {
        return -1;
    }
}