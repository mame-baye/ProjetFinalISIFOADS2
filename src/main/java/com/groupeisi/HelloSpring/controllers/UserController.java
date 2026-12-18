package com.groupeisi.HelloSpring.controllers;

import com.groupeisi.HelloSpring.config.OpenApiConfig;
import com.groupeisi.HelloSpring.dto.AdminCreateUserRequest;
import com.groupeisi.HelloSpring.dto.ErrorResponse;
import com.groupeisi.HelloSpring.dto.UserResponse;
import com.groupeisi.HelloSpring.dto.UserUpdateRequest;
import com.groupeisi.HelloSpring.services.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/users")
@Tag(name = "Utilisateurs", description = "Gestion des comptes : ADMIN uniquement")
@SecurityRequirement(name = OpenApiConfig.BEARER_SCHEME)
@ApiResponse(responseCode = "401", description = "Token absent, invalide ou expire",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
@ApiResponse(responseCode = "403", description = "Role ADMIN requis",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    @Operation(summary = "Lister les utilisateurs (ADMIN)")
    @ApiResponse(responseCode = "200", description = "Liste des utilisateurs, sans mot de passe ni hachage")
    public List<UserResponse> list() {
        return userService.findAll();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulter un utilisateur (ADMIN)")
    @ApiResponse(responseCode = "200", description = "Utilisateur trouve")
    @ApiResponse(responseCode = "400", description = "Identifiant mal forme",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "404", description = "Utilisateur inexistant",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public UserResponse get(@PathVariable Long id) {
        return userService.findById(id);
    }

    @PostMapping
    @Operation(summary = "Creer un utilisateur et son role (ADMIN)")
    @ApiResponse(responseCode = "201", description = "Utilisateur cree, en-tete Location renseigne")
    @ApiResponse(responseCode = "400", description = "Donnees invalides ou role inconnu",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "409", description = "Email deja utilise",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public ResponseEntity<UserResponse> create(@Valid @RequestBody AdminCreateUserRequest request) {
        UserResponse created = userService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Modifier un utilisateur (ADMIN)",
            description = "name, email et role sont obligatoires. Si password est omis, le hachage existant est conserve.")
    @ApiResponse(responseCode = "200", description = "Utilisateur modifie")
    @ApiResponse(responseCode = "400", description = "Donnees invalides, role inconnu ou password invalide",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "404", description = "Utilisateur inexistant (un PUT ne cree rien)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "409", description = "Email deja utilise par un autre compte",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public UserResponse update(@PathVariable Long id, @Valid @RequestBody UserUpdateRequest request) {
        return userService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Supprimer un utilisateur (ADMIN)")
    @ApiResponse(responseCode = "204", description = "Utilisateur supprime, sans corps")
    @ApiResponse(responseCode = "400", description = "Identifiant mal forme",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "404", description = "Utilisateur inexistant",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        userService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
