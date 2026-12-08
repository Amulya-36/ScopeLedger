package com.scopeledger.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.scopeledger.entity.Types.Role;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.Optional;

@Component
public class JwtTokenProvider {
    private static final Base64.Encoder ENCODER = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder DECODER = Base64.getUrlDecoder();
    private static final String HEADER = ENCODER.encodeToString("{\"alg\":\"HS256\",\"typ\":\"JWT\"}".getBytes(StandardCharsets.UTF_8));
    private final ObjectMapper json;
    private final byte[] secret;

    public JwtTokenProvider(ObjectMapper json, @Value("${jwt.secret}") String secret) {
        this.json = json;
        this.secret = secret.getBytes(StandardCharsets.UTF_8);
        if (this.secret.length < 32) throw new IllegalStateException("JWT_SECRET must be at least 32 bytes");
    }

    public String issue(SessionUser user) {
        try {
            long now = Instant.now().getEpochSecond();
            byte[] claims = json.writeValueAsBytes(Map.of("sub", user.email(), "userId", user.userId(),
                    "role", user.role().name(), "iat", now, "exp", now + 28_800));
            String signed = HEADER + "." + ENCODER.encodeToString(claims);
            return signed + "." + ENCODER.encodeToString(signature(signed));
        } catch (Exception ex) {
            throw new IllegalStateException("Unable to issue JWT", ex);
        }
    }

    public Optional<SessionUser> verify(String token) {
        try {
            String[] pieces = token.split("\\.", -1);
            if (pieces.length != 3 || !HEADER.equals(pieces[0])
                    || !MessageDigest.isEqual(signature(pieces[0] + "." + pieces[1]), DECODER.decode(pieces[2]))) {
                return Optional.empty();
            }
            var claims = json.readTree(DECODER.decode(pieces[1]));
            long now = Instant.now().getEpochSecond();
            if (claims.required("exp").longValue() <= now || claims.required("iat").longValue() > now) {
                return Optional.empty();
            }
            return Optional.of(new SessionUser(claims.required("userId").longValue(),
                    claims.required("sub").textValue(), Role.valueOf(claims.required("role").textValue())));
        } catch (Exception ex) {
            return Optional.empty();
        }
    }

    private byte[] signature(String value) throws java.security.GeneralSecurityException {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret, "HmacSHA256"));
        return mac.doFinal(value.getBytes(StandardCharsets.US_ASCII));
    }
}