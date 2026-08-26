package com.dangerarmy.apigateway.filter;

import com.dangerarmy.apigateway.services.GlobalErrorHandler;
import io.github.bucket4j.Bucket;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
@RequiredArgsConstructor
@Slf4j
public class RateLimitingFilter implements GlobalFilter, Ordered {

    private final GlobalErrorHandler globalErrorHandler;
    private final Map<String, Bucket> cache = new ConcurrentHashMap<>();

    private Bucket newBucket(int limit){
        return Bucket.builder()
                .addLimit(limitPerMinute -> limitPerMinute
                        .capacity(limit)
                        .refillGreedy(limit, Duration.ofMinutes(1))
                )
                .build();
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String path = exchange.getRequest().getURI().getPath();
        String ip = exchange.getRequest().getRemoteAddress().getAddress().getHostAddress();

        String key;
        int limit;

        if(path.startsWith("/auth/req")){
            key = "auth_gateway_limit:"+ip;
            limit=6;
        }else if(path.startsWith("/notes/api")){
            String userId = exchange.getRequest().getHeaders().getFirst("X-User-Id");
            if(userId == null) userId = ip;
            key = "notes_gateway_limit:"+userId;
            limit=15;
        }else{
            return chain.filter(exchange);
        }

        Bucket bucket = cache.computeIfAbsent(key, k -> newBucket(limit));

        if(bucket.tryConsume(1)){
            return chain.filter(exchange);
        }else{
            log.warn("User with key :{} is spamming for path :{}",key, path );
            return globalErrorHandler.onError(exchange, "Slow down bro, Chill for a min", HttpStatus.TOO_MANY_REQUESTS);
        }
    }

    @Override
    public int getOrder() {
        return -10;
    }
}
