package vn.ifine.api_gateway.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;
import vn.ifine.api_gateway.dto.ErrorResponse;
import vn.ifine.api_gateway.util.GatewayMessageConstants;
import vn.ifine.api_gateway.util.GatewayMessageResolver;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Locale;

@Component
public class GatewaySecurityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GatewaySecurityExceptionHandler.class);
    private final GatewayMessageResolver messageResolver;
    private final ObjectMapper objectMapper;

    public GatewaySecurityExceptionHandler(GatewayMessageResolver messageResolver, ObjectMapper objectMapper) {
        this.messageResolver = messageResolver;
        this.objectMapper = objectMapper;
    }

    public Mono<Void> handleAuthentication(ServerWebExchange exchange, AuthenticationException ex) {
        log.warn(
            "Unauthorized access at path={} reason={} detail={}",
            exchange.getRequest().getPath().value(),
            resolveUnauthorizedReason(ex),
            ex.getMessage()
        );
        return writeError(
            exchange,
            HttpStatus.UNAUTHORIZED,
            messageResolver.getMessage(exchange, GatewayMessageConstants.GENERIC_UNAUTHORIZED),
            GatewayMessageConstants.AUTH_UNAUTHORIZED
        );
    }

    public Mono<Void> handleAccessDenied(ServerWebExchange exchange, AccessDeniedException denied) {
        log.warn(
            "Access denied at path={} detail={}",
            exchange.getRequest().getPath().value(),
            denied.getMessage()
        );
        return writeError(
            exchange,
            HttpStatus.FORBIDDEN,
            messageResolver.getMessage(exchange, GatewayMessageConstants.ACCESS_DENIED),
            GatewayMessageConstants.AUTH_FORBIDDEN
        );
    }

    private Mono<Void> writeError(
            ServerWebExchange exchange,
            HttpStatus status,
            String message,
            String errorCode
    ) {

        if (exchange.getResponse().isCommitted()) {
            log.warn(
                    "Cannot write error response because response already committed. path={}",
                    exchange.getRequest().getPath()
            );
            return Mono.empty();
        }

        exchange.getResponse().setStatusCode(status);
        exchange.getResponse().getHeaders().setContentType(MediaType.APPLICATION_JSON);

        ErrorResponse response = new ErrorResponse(
                false,
                message,
                errorCode,
                Instant.now()
        );

        try {
            byte[] bytes = objectMapper.writeValueAsBytes(response);
            DataBuffer buffer = exchange.getResponse()
                    .bufferFactory()
                    .wrap(bytes);

            return exchange.getResponse().writeWith(Mono.just(buffer));

        } catch (Exception e) {
            log.error("Error writing response", e);
            return exchange.getResponse().setComplete();
        }
    }

    private String resolveUnauthorizedReason(Throwable ex) {
        Throwable root = ex;
        while (root.getCause() != null) {
            root = root.getCause();
        }

        String detail = root.getMessage();
        if (detail == null) {
            return "TOKEN_INVALID";
        }

        String value = detail.toLowerCase(Locale.ROOT);
        if (value.contains("expired")) {
            return "TOKEN_EXPIRED";
        }
        if (value.contains("malformed") || value.contains("invalid jwt") || value.contains("compact") || value.contains("decode")) {
            return "TOKEN_MALFORMED";
        }
        if (value.contains("signature")) {
            return "TOKEN_SIGNATURE_INVALID";
        }
        if (value.contains("issuer")) {
            return "TOKEN_ISSUER_INVALID";
        }

        return "TOKEN_INVALID";
    }
}



