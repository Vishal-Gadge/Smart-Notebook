package com.dangerarmy.apigateway.filter;

import com.dangerarmy.apigateway.services.GlobalErrorHandler;
import com.dangerarmy.apigateway.services.JwtUtil;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpCookie;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.Objects;

@Component
@Slf4j
@RequiredArgsConstructor
public class AuthenticationFilter implements GlobalFilter, Ordered {

    private final JwtUtil jwtUtil;
    private final GlobalErrorHandler errorHandler;

    @Value("${internal.secret}")
    private String internalSecret;

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String path = exchange.getRequest().getURI().getPath();

        // 1. Skip JWT check for /auth/req which are login, signup, forgot pass and static rss
        if (path.startsWith("/auth/req/") || path.startsWith("/auth/js") || path.startsWith("/auth/css")
            || path.startsWith("/auth/images") || path.startsWith("/auth/html")
            || path.startsWith("/notes/health") || path.startsWith("/auth/health")) {
            ServerHttpRequest mutatedRequest = exchange.getRequest().mutate()
                    .header("X-Internal-Secret", internalSecret)
                    .build();

            return chain.filter(exchange.mutate().request(mutatedRequest).build());
        }

        // 1.1. Skip JWT check if it has X-Internal-Secret means coming from internal services through feign
        String secretHeader = exchange.getRequest().getHeaders().getFirst("X-Internal-Secret");
        if(Objects.equals(secretHeader,internalSecret)){
            return chain.filter(exchange);
        }

        // 2. Get token from COOKIE
        HttpCookie tokenCookie = exchange.getRequest().getCookies().getFirst("jwt");

        if (tokenCookie == null) {
            return errorHandler.onError(exchange, "Missing Token Cookie", HttpStatus.UNAUTHORIZED);
        }

        String token = tokenCookie.getValue();

        // 3. Validate token and take userId
        Claims claims;
        Long userId;
        try {
            claims = jwtUtil.extractClaims(token);
            userId = ((Number) claims.get("id")).longValue();
        }catch (ExpiredJwtException e){
            return errorHandler.onError(exchange, "JWT expired, Go login again",HttpStatus.UNAUTHORIZED);
        } catch (JwtException e) {
            return errorHandler.onError(exchange, "Invalid JWT, Go login again", HttpStatus.UNAUTHORIZED);
        }

        // 4. Role check for admin routes
        if (path.startsWith("/auth/admin") && !jwtUtil.hasRole(claims, "ADMIN")) {
            log.info("ADMIN role required for path :{}",path);
            return errorHandler.onError(exchange, "Forbidden: ADMIN role required", HttpStatus.FORBIDDEN);
        }

        // 5. Add userId, roles to headers so downstream services can use it and secret so they can identify
        String roles = claims.get("roles").toString();
        System.out.println("Roles are :"+roles);
        ServerHttpRequest mutatedRequest = exchange.getRequest().mutate()
                .header("X-Internal-Secret",internalSecret)
                .header("X-User-Id",String.valueOf(userId))
                .header("X-User-Roles",roles)
                .build();

        return chain.filter(exchange.mutate().request(mutatedRequest).build());
    }

    @Override
    public int getOrder() {
        return -20;
    }
}