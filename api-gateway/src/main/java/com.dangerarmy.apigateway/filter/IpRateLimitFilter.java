package com.dangerarmy.apigateway.filter;

import com.dangerarmy.apigateway.services.GlobalErrorHandler;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.time.Duration;

@Component
@RequiredArgsConstructor
@Slf4j
public class IpRateLimitFilter implements GlobalFilter, Ordered {

    private final RedisTemplate<String, String> redisTemplate;
    private final GlobalErrorHandler globalErrorHandler;

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String path = exchange.getRequest().getURI().getPath();
        log.info("Api Gateway IP Rate Limit Filter running for path :{}",path);

        if(!path.startsWith("/auth/req/") && !path.startsWith("/notes/api/")){
            return chain.filter(exchange);
        }

        String ip = exchange.getRequest().getRemoteAddress().getAddress().getHostAddress();
        String key = "gateway_IpRateLimit_"+ip;

        Long attempts = redisTemplate.opsForValue().increment(key);
        if(attempts == 1){
            redisTemplate.expire(key, Duration.ofMinutes(1));
        }

        if(attempts == 100){
            log.warn("User with key :{} is spamming for path :{}",key, path );
            redisTemplate.expire(key, Duration.ofMinutes(5));
        }

        if(attempts >= 100){
            return globalErrorHandler.onError(exchange, "Slow down bro, Chill for 5 min now", HttpStatus.TOO_MANY_REQUESTS);
        }

        return chain.filter(exchange);
    }

    @Override
    public int getOrder() {
        return -30;
    }
}
