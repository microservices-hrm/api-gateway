package vn.ifine.api_gateway.security;

import vn.ifine.api_gateway.util.GatewayMessageConstants;

import java.security.KeyFactory;
import java.security.PublicKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;

public final class KeyParser {

    private KeyParser() {
    }

    public static RSAPublicKey parseRsaPublicKey(String pem) {
        try {
            String normalized = pem
                .replace("-----BEGIN PUBLIC KEY-----", "")
                .replace("-----END PUBLIC KEY-----", "")
                .replaceAll("\\s", "");
            byte[] bytes = Base64.getDecoder().decode(normalized);
            X509EncodedKeySpec keySpec = new X509EncodedKeySpec(bytes);
            PublicKey publicKey = KeyFactory.getInstance("RSA").generatePublic(keySpec);
            return (RSAPublicKey) publicKey;
        } catch (Exception ex) {
            throw new IllegalStateException(GatewayMessageConstants.INVALID_PUBLIC_KEY, ex);
        }
    }
}

