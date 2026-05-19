package vn.ifine.api_gateway.model;

import java.time.Instant;

public record SessionCacheEntry(Long userId, boolean isActive, Instant expiredAt) {
}