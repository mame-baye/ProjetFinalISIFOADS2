package com.groupeisi.HelloSpring.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

@Schema(description = "Identifiants de connexion")
public record LoginRequest(
        @Schema(example = "awa.diop@example.test")
        @NotBlank(message = "L'email est obligatoire")
        String email,

        @Schema(example = "<mot_de_passe_fictif>")
        @NotNull(message = "Le mot de passe est obligatoire")
        String password) {

    public LoginRequest {
        email = TextNormalizer.email(email);
    }
}
