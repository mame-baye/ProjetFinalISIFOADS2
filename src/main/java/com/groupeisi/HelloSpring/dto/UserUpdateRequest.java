package com.groupeisi.HelloSpring.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonSetter;
import com.groupeisi.HelloSpring.entities.Role;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Modification d'un utilisateur par un ADMIN.
 * Classe (et non record) pour distinguer un password omis (hachage conserve) d'un password null (400).
 */
@Schema(description = "Modification d'un utilisateur : password facultatif (omis = hachage conserve)")
public class UserUpdateRequest {

    @Schema(example = "Moussa Fall")
    @NotBlank(message = "Le nom est obligatoire")
    @Size(min = 2, max = 100, message = "Le nom doit contenir entre 2 et 100 caracteres")
    private String name;

    @Schema(example = "moussa.fall@example.test")
    @NotBlank(message = "L'email est obligatoire")
    @Size(max = 254, message = "L'email doit contenir au plus 254 caracteres")
    @Email(message = "Format d'email invalide")
    @Pattern(regexp = ".+@.+\\..+", message = "Format d'email invalide")
    private String email;

    @Schema(example = "ADMIN", allowableValues = {"USER", "ADMIN"})
    @NotNull(message = "Le role est obligatoire (USER ou ADMIN)")
    private Role role;

    @Schema(description = "Facultatif. Si fourni, il doit etre valide (8 a 72 caracteres)", example = "<nouveau_mot_de_passe_fictif>")
    private String password;

    @JsonIgnore
    private boolean passwordProvided;

    public String getName() { return name; }
    public void setName(String name) { this.name = TextNormalizer.trim(name); }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = TextNormalizer.email(email); }

    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }

    public String getPassword() { return password; }

    /** Appele par Jackson uniquement si la propriete est presente (meme avec la valeur null). */
    @JsonSetter("password")
    public void setPassword(String password) {
        this.password = password;
        this.passwordProvided = true;
    }

    @JsonIgnore
    public boolean isPasswordProvided() { return passwordProvided; }
}
