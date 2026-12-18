package com.groupeisi.HelloSpring.services;

import com.groupeisi.HelloSpring.dto.LoginRequest;
import com.groupeisi.HelloSpring.dto.LoginResponse;
import com.groupeisi.HelloSpring.entities.User;
import com.groupeisi.HelloSpring.exceptions.InvalidCredentialsException;
import com.groupeisi.HelloSpring.repositories.UserRepository;
import com.groupeisi.HelloSpring.security.JwtService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.UUID;

@Service
public class AuthService {

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    /** Hachage factice (genere au demarrage) : meme travail BCrypt si l'email est inconnu. */
    private final String dummyHash;

    public AuthService(UserRepository users, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.dummyHash = passwordEncoder.encode(UUID.randomUUID().toString());
    }

    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {
        Optional<User> user = users.findByEmail(request.email());   // email deja normalise par le DTO
        String password = request.password();   // jamais modifie
        boolean tooLongForBcrypt = password.getBytes(StandardCharsets.UTF_8).length > 72;
        String hash = user.map(User::getPasswordHash).orElse(dummyHash);
        boolean matches = !tooLongForBcrypt && passwordEncoder.matches(password, hash);

        // Meme message pour un email inconnu et un mauvais mot de passe.
        if (user.isEmpty() || !matches) {
            throw new InvalidCredentialsException();
        }
        return new LoginResponse(jwtService.generateToken(user.get().getId()), "Bearer", jwtService.getTtlSeconds());
    }
}
