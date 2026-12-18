package com.groupeisi.HelloSpring.dto;

import com.groupeisi.HelloSpring.entities.Role;
import com.groupeisi.HelloSpring.entities.User;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Utilisateur (ni mot de passe ni hachage)")
public record UserResponse(
        @Schema(example = "1") Long id,
        @Schema(example = "Awa Diop") String name,
        @Schema(example = "awa.diop@example.test") String email,
        @Schema(example = "USER") Role role) {

    public static UserResponse from(User user) {
        return new UserResponse(user.getId(), user.getName(), user.getEmail(), user.getRole());
    }
}
