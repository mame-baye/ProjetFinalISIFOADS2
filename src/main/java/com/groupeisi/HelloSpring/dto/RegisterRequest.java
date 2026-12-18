package com.groupeisi.HelloSpring.dto;

import com.fasterxml.jackson.databind.JsonNode;
import com.groupeisi.HelloSpring.dto.validation.ValidPassword;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Schema(description = "Inscription publique : le role USER est attribue par le serveur")
public record RegisterRequest(
        @Schema(example = "Awa Diop")
        @NotBlank(message = "Le nom est obligatoire")
        @Size(min = 2, max = 100, message = "Le nom doit contenir entre 2 et 100 caracteres")
        String name,

        @Schema(example = "awa.diop@example.test")
        @NotBlank(message = "L'email est obligatoire")
        @Size(max = 254, message = "L'email doit contenir au plus 254 caracteres")
        @Email(message = "Format d'email invalide")
        @Pattern(regexp = ".+@.+\\..+", message = "Format d'email invalide")
        String email,

        @Schema(example = "<mot_de_passe_fictif>")
        @ValidPassword
        String password,

        /** Detecte la presence d'un champ role (meme null) afin de la refuser avec un 400. */
        @Schema(hidden = true)
        JsonNode role) {

    public RegisterRequest {
        name = TextNormalizer.trim(name);
        email = TextNormalizer.email(email);
    }
}
