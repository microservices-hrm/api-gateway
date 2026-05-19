package vn.ifine.api_gateway.dto;

import java.time.Instant;

public record ErrorResponse(
        boolean success,
        String message,
        String errorCode,
        Instant timestamp
) {
}