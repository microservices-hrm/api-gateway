package vn.ifine.api_gateway.util;

public final class GatewayMessageConstants {

    public static final String GENERIC_UNAUTHORIZED = "gateway.auth.generic.unauthorized";
    public static final String AUTH_UNAUTHORIZED = "AUTH_UNAUTHORIZED";
    public static final String ACCESS_DENIED = "gateway.auth.access.denied";
    public static final String AUTH_FORBIDDEN = "AUTH_FORBIDDEN";
    public static final String TOKEN_MISSING_JTI = "gateway.auth.token.missing-jti";
    public static final String TOKEN_REVOKED = "gateway.auth.token.revoked";
    public static final String TOKEN_MISSING_SUBJECT = "gateway.auth.token.missing-subject";
    public static final String TOKEN_INVALID_SESSION_ID = "gateway.auth.token.invalid-session-id";
    public static final String TOKEN_VERSION_INVALID = "gateway.auth.token.version-invalid";
    public static final String INVALID_PUBLIC_KEY = "gateway.key.public.invalid";

    public static final String SESSION_INACTIVE = "gateway.session.inactive";
    public static final String SESSION_EXPIRED = "gateway.session.expired";
    public static final String SESSION_USER_MISMATCH = "gateway.session.user-mismatch";

    private GatewayMessageConstants() {
    }
}
