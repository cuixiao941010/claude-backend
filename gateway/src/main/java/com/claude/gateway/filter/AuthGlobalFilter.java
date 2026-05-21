package com.claude.gateway.filter;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.data.redis.core.ReactiveRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.List;

@Slf4j
@Component
public class AuthGlobalFilter implements GlobalFilter, Ordered {

    private static final List<String> WHITE_LIST = List.of(
            "/auth/login", "/auth/register", "/auth/refresh",
            "/dict/", "/biz/"
    );

    private final ReactiveRedisTemplate<String, String> reactiveRedisTemplate;
    private final SecretKey secretKey;

    public AuthGlobalFilter(ReactiveRedisTemplate<String, String> reactiveRedisTemplate,
                            @Value("${jwt.secret}") String secret) {
        this.reactiveRedisTemplate = reactiveRedisTemplate;
        this.secretKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String path = exchange.getRequest().getURI().getPath();

        for (String white : WHITE_LIST) {
            if (path.startsWith(white)) {
                return chain.filter(exchange);
            }
        }

        String token = extractToken(exchange);
        if (!StringUtils.hasText(token)) {
            return writeError(exchange, "未提供Token");
        }

        return reactiveRedisTemplate.hasKey("token:" + token)
                .flatMap(exists -> {
                    if (Boolean.FALSE.equals(exists)) {
                        return writeError(exchange, "Token已失效");
                    }

                    try {
                        Claims claims = Jwts.parser()
                                .verifyWith(secretKey)
                                .build()
                                .parseSignedClaims(token)
                                .getPayload();

                        List<String> permissions = claims.get("permissions", List.class);
                        ServerWebExchange mutatedExchange = exchange.mutate()
                                .request(exchange.getRequest().mutate()
                                        .header("X-User-Id", claims.getSubject())
                                        .header("X-Username", claims.get("username", String.class))
                                        .header("X-Roles", String.join(",", claims.get("roles", List.class)))
                                        .header("X-Permissions", permissions != null ? String.join(",", permissions) : "")
                                        .build())
                                .build();

                        return chain.filter(mutatedExchange);

                    } catch (Exception e) {
                        return writeError(exchange, "Token无效或已过期");
                    }
                });
    }

    @Override
    public int getOrder() {
        return -100;
    }

    private String extractToken(ServerWebExchange exchange) {
        String header = exchange.getRequest().getHeaders().getFirst("Authorization");
        if (StringUtils.hasText(header) && header.startsWith("Bearer ")) {
            return header.substring(7);
        }
        return null;
    }

    private Mono<Void> writeError(ServerWebExchange exchange, String message) {
        exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
        exchange.getResponse().getHeaders().setContentType(MediaType.APPLICATION_JSON);
        String body = "{\"code\":401,\"message\":\"" + message + "\",\"data\":null}";
        DataBuffer buffer = exchange.getResponse().bufferFactory()
                .wrap(body.getBytes(StandardCharsets.UTF_8));
        return exchange.getResponse().writeWith(Mono.just(buffer));
    }
}
