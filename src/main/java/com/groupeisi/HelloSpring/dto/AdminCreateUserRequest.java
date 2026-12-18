package com.groupeisi.HelloSpring.dto;

import com.groupeisi.HelloSpring.dto.validation.ValidPassword;
import com.groupeisi.HelloSpring.entities.Role;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Schema(description = "Creation d'un utilisateur par un ADMIN")
public record AdminCreateUserRequest(
        @Schema(example = "Moussa Fall")
        @NotBlank(message = "Le nom est obligatoire")
        @Size(min = 2, max = 100, message = "Le nom doit contenir entre 2 et 100 caracteres")
        String name,

        @Schema(example = "moussa.fall@example.test")
        @NotBlank(message = "L'email est obligatoire")
        @Size(max = 254, message = "L'email doit contenir au plus 254 caracteres")
        @Email(message = "Format d'email invalide")
        @Pattern(regexp = ".+@.+\\..+", message = "Format d'email invalide")
        String email,

        @Schema(example = "<mot_de_passe_fictif>")
        @ValidPassword
        String password,

        @Schema(example = "USER", allowableValues = {"USER", "ADMIN"})
        @NotNull(message = "Le role est obligatoire (USER ou ADMIN)")
        Role role) {

    public AdminCreateUserRequest {
        name = TextNormalizer.trim(name);
        email = TextNormalizer.email(email);
    }
}
