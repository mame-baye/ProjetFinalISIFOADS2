package com.groupeisi.HelloSpring.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Jeton JWT emis a la connexion")
public record LoginResponse(
        @Schema(example = "eyJhbGciOiJIUzI1NiJ9...") String accessToken,
        @Schema(example = "Bearer") String tokenType,
        @Schema(description = "Duree de validite en secondes", example = "900") long expiresIn) {
}
