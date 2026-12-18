package com.groupeisi.HelloSpring.security;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/** Parametres JWT lus depuis l'environnement (JWT_SECRET_BASE64, JWT_TTL_SECONDS). Aucune valeur de secours. */
@Validated
@ConfigurationProperties(prefix = "app.jwt")
public record JwtProperties(
        @NotBlank(message = "JWT_SECRET_BASE64 est obligatoire") String secretBase64,
        @Min(value = 1, message = "JWT_TTL_SECONDS doit etre positif") long ttlSeconds) {
}
