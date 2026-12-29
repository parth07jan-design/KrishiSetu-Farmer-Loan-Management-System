package com.krishisetu.backend.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.krishisetu.backend.config.AppProperties;
import com.krishisetu.backend.entity.Role;
import com.krishisetu.backend.entity.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

@Service
public class TokenService {

    private static final Logger log = LoggerFactory.getLogger(TokenService.class);
    private static final String HMAC_ALG = "HmacSHA256";
    private static final Base64.Encoder B64_ENC = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder B64_DEC = Base64.getUrlDecoder();

    private final byte[] secretKey;
    private final long expirySeconds;
    private final ObjectMapper objectMapper;

    public TokenService(AppProperties properties, ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
        this.expirySeconds = Math.max(1, properties.getSecurity().getTokenExpiryHours()) * 3600L;
        String configured = properties.getSecurity().getTokenSecret();
        if (configured == null || configured.isBlank() || configured.startsWith("CHANGE_THIS")) {
            byte[] generated = new byte[48];
            new SecureRandom().nextBytes(generated);
            this.secretKey = generated;
            log.warn("No APP_TOKEN_SECRET configured; generated ephemeral session key for this runtime. " +
                    "Set app.security.token-secret in application-local.properties for persistent sessions across restarts.");
        } else {
            this.secretKey = configured.getBytes(StandardCharsets.UTF_8);
        }
    }

    public String createToken(User user) {
        try {
            long now = Instant.now().getEpochSecond();
            Map<String, Object> header = Map.of("alg", "HS256", "typ", "JWT");
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("sub", user.getId());
            payload.put("email", user.getEmail());
            payload.put("name", user.getFullName());
            payload.put("role", user.getRole().name());
            payload.put("iat", now);
            payload.put("exp", now + expirySeconds);

            String h = B64_ENC.encodeToString(objectMapper.writeValueAsBytes(header));
            String p = B64_ENC.encodeToString(objectMapper.writeValueAsBytes(payload));
            String sig = sign(h + "." + p);
            return h + "." + p + "." + sig;
        } catch (Exception e) {
            throw new IllegalStateException("Unable to generate auth token", e);
        }
    }

    @SuppressWarnings("unchecked")
    public Optional<CurrentUser> verifyToken(String token) {
        if (token == null || token.isBlank()) return Optional.empty();
        String[] parts = token.split("\\.");
        if (parts.length != 3) return Optional.empty();
        try {
            String signingInput = parts[0] + "." + parts[1];
            String expectedSig = sign(signingInput);
            if (!MessageDigest.isEqual(
                    expectedSig.getBytes(StandardCharsets.UTF_8),
                    parts[2].getBytes(StandardCharsets.UTF_8))) {
                return Optional.empty();
            }
            Map<String, Object> payload = objectMapper.readValue(B64_DEC.decode(parts[1]), Map.class);
            long exp = ((Number) payload.get("exp")).longValue();
            if (Instant.now().getEpochSecond() > exp) {
                return Optional.empty();
            }
            Long userId = ((Number) payload.get("sub")).longValue();
            String email = String.valueOf(payload.get("email"));
            String name = String.valueOf(payload.get("name"));
            Role role = Role.valueOf(String.valueOf(payload.get("role")));
            return Optional.of(new CurrentUser(userId, email, name, role));
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    private String sign(String data) throws Exception {
        Mac mac = Mac.getInstance(HMAC_ALG);
        mac.init(new SecretKeySpec(secretKey, HMAC_ALG));
        byte[] digest = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
        return B64_ENC.encodeToString(digest);
    }
}
