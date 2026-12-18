package com.groupeisi.HelloSpring.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jws;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import java.util.Optional;

/** Emission et verification des JWT signes en HS256. Le jeton n'est jamais journalise. */
@Service
public class JwtService {

    private static final int MIN_KEY_BYTES = 32;
    private static final String EXPECTED_ALGORITHM = "HS256";

    private final SecretKey key;
    private final long ttlSeconds;

    public JwtService(JwtProperties properties) {
        byte[] keyBytes;
        try {
            keyBytes = Base64.getDecoder().decode(properties.secretBase64().trim());
        } catch (IllegalArgumentException e) {
            throw new IllegalStateException("JWT_SECRET_BASE64 n'est pas une chaine Base64 valide");
        }
        if (keyBytes.length < MIN_KEY_BYTES) {
            throw new IllegalStateException(
                    "JWT_SECRET_BASE64 doit representer au moins 32 octets une fois decodee (cle aleatoire)");
        }
        this.key = new SecretKeySpec(keyBytes, "HmacSHA256");
        this.ttlSeconds = properties.ttlSeconds();
    }

    public long getTtlSeconds() {
        return ttlSeconds;
    }

    public String generateToken(Long userId) {
        return generateToken(userId, Instant.now(), ttlSeconds);
    }

    /** Surcharge utile aux tests (jeton deja expire, par exemple). */
    public String generateToken(Long userId, Instant issuedAt, long validitySeconds) {
        return Jwts.builder()
                .subject(String.valueOf(userId))
                .issuedAt(Date.from(issuedAt))
                .expiration(Date.from(issuedAt.plusSeconds(validitySeconds)))
                .signWith(key, Jwts.SIG.HS256)
                .compact();
    }

    /**
     * Verifie la signature, l'algorithme attendu et l'expiration.
     * Retourne l'identifiant utilisateur (sujet) ou vide si le jeton est non signe, modifie, mal forme ou expire.
     */
    public Optional<Long> parseUserId(String token) {
        try {
            Jws<Claims> jws = Jwts.parser().verifyWith(key).build().parseSignedClaims(token);
            if (!EXPECTED_ALGORITHM.equals(jws.getHeader().getAlgorithm())) {
                return Optional.empty();
            }
            Claims claims = jws.getPayload();
            if (claims.getExpiration() == null || claims.getSubject() == null) {
                return Optional.empty();
            }
            return Optional.of(Long.valueOf(claims.getSubject()));
        } catch (JwtException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
