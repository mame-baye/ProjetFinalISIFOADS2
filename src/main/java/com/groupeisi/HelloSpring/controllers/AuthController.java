package com.groupeisi.HelloSpring.controllers;

import com.groupeisi.HelloSpring.dto.ErrorResponse;
import com.groupeisi.HelloSpring.dto.LoginRequest;
import com.groupeisi.HelloSpring.dto.LoginResponse;
import com.groupeisi.HelloSpring.dto.RegisterRequest;
import com.groupeisi.HelloSpring.dto.UserResponse;
import com.groupeisi.HelloSpring.services.AuthService;
import com.groupeisi.HelloSpring.services.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Authentification", description = "Routes publiques : inscription et connexion")
public class AuthController {

    private final UserService userService;
    private final AuthService authService;

    public AuthController(UserService userService, AuthService authService) {
        this.userService = userService;
        this.authService = authService;
    }

    @PostMapping("/register")
    @Operation(summary = "Inscrire un compte USER (public)", security = {})
    @ApiResponse(responseCode = "201", description = "Compte cree avec le role USER")
    @ApiResponse(responseCode = "400", description = "Donnees invalides ou champ role present",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "409", description = "Email deja utilise",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public ResponseEntity<UserResponse> register(@Valid @RequestBody RegisterRequest request) {
        UserResponse created = userService.register(request);
        URI location = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/api/users/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PostMapping("/login")
    @Operation(summary = "Authentifier et recevoir un JWT (public)", security = {})
    @ApiResponse(responseCode = "200", description = "Jeton JWT emis")
    @ApiResponse(responseCode = "400", description = "Corps mal forme ou champ manquant",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "401", description = "Identifiants incorrects",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }
}
