package vn.ifine.api_gateway.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.micrometer.common.util.StringUtils;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.data.redis.core.ReactiveRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;
import vn.ifine.api_gateway.dto.ErrorResponse;
import vn.ifine.api_gateway.model.SessionCacheEntry;
import vn.ifine.api_gateway.util.GatewayMessageConstants;
import vn.ifine.api_gateway.util.GatewayMessageResolver;

import java.time.Instant;

@Component
@RequiredArgsConstructor
public class SessionValidationFilter implements GlobalFilter, Ordered {

    private static final Logger log = LoggerFactory.getLogger(SessionValidationFilter.class);
    private static final String CLAIM_SESSION_ID = "session_id";
    private static final String SESSION_PREFIX = "session:";

    private final ReactiveRedisTemplate<String, SessionCacheEntry> sessionRedisTemplate;
    private final GatewayMessageResolver messageResolver;
    private final ObjectMapper objectMapper;

    @Override
    public Mono<Void> filter(
            ServerWebExchange exchange,
            GatewayFilterChain chain
    ) {

        String path = exchange.getRequest().getPath().value();

        if (isPublicPath(path)) {
            return chain.filter(exchange);
        }

        return exchange.getPrincipal()
                .cast(Authentication.class)
                .map(Authentication::getPrincipal)
                .cast(Jwt.class)
                .flatMap(jwt -> {

                    Long userId = parseLong(jwt.getSubject());

                    if (userId == null) {
                        return unauthorized(
                                exchange,
                                "Invalid subject"
                        );
                    }

                    Long sessionId = parseLong(
                            jwt.getClaim(CLAIM_SESSION_ID)
                    );

                    if (sessionId == null) {
                        return unauthorized(
                                exchange,
                                "Invalid session id"
                        );
                    }

                    return sessionRedisTemplate.opsForValue()
                            .get(buildKey(sessionId))
                            .switchIfEmpty(
                                    unauthorized(exchange, "Session not found")
                                            .then(Mono.empty())
                            )
                            .flatMap(session -> {

                                if (!session.isActive()) {
                                    return unauthorized(
                                            exchange,
                                            "Session inactive"
                                    );
                                }

                                if (session.userId() == null || session.expiredAt() == null) {
                                    return unauthorized(
                                            exchange,
                                            "Session data invalid"
                                    );
                                }

                                if (!session.userId().equals(userId)) {
                                    return unauthorized(
                                            exchange,
                                            "Session user mismatch"
                                    );
                                }

                                if (session.expiredAt()
                                        .isBefore(Instant.now())) {

                                    return unauthorized(
                                            exchange,
                                            "Session expired"
                                    );
                                }

                                return chain.filter(exchange);
                            });
                })
                .onErrorResume(ClassCastException.class, ex ->
                        unauthorized(exchange, "Invalid authentication principal")
                )
                .switchIfEmpty(
                        unauthorized(exchange, "Unauthenticated")
                );
    }

    @Override
    public int getOrder() {
        return -200;
    }

    private String buildKey(Long sessionId) {
        return SESSION_PREFIX + sessionId;
    }

    private boolean isPublicPath(String path) {
        return path.startsWith("/api/v1/auth/login")
                || path.startsWith("/api/v1/auth/refresh")
                || path.startsWith("/api/v1/auth/forgot-password")
                || path.startsWith("/api/v1/auth/reset-password")
                || path.startsWith("/actuator/health");
    }

    private Long parseLong(String value) {
        if (StringUtils.isBlank(value)) {
            return null;
        }
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private Mono<Void> unauthorized(
            ServerWebExchange exchange,
            String reason
    ) {
        log.warn("Unauthorized request path={} reason={}", exchange.getRequest().getPath().value(), reason);
        exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
        exchange.getResponse().getHeaders().setContentType(MediaType.APPLICATION_JSON);

        ErrorResponse response = new ErrorResponse(
                false,
                messageResolver.getMessage(
                        exchange,
                        GatewayMessageConstants.GENERIC_UNAUTHORIZED
                ),
                GatewayMessageConstants.AUTH_UNAUTHORIZED,
                Instant.now()
        );

        try {
            byte[] body = objectMapper.writeValueAsBytes(response);
            return exchange.getResponse().writeWith(Mono.just(exchange.getResponse().bufferFactory().wrap(body)));
        } catch (Exception ex) {
            log.error("Failed to serialize error response", ex);
            exchange.getResponse()
                    .setStatusCode(HttpStatus.INTERNAL_SERVER_ERROR);
            return exchange.getResponse().setComplete();
        }
    }
}
