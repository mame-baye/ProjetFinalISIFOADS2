package com.groupeisi.HelloSpring.services;

import com.groupeisi.HelloSpring.dto.AdminCreateUserRequest;
import com.groupeisi.HelloSpring.dto.RegisterRequest;
import com.groupeisi.HelloSpring.dto.UserResponse;
import com.groupeisi.HelloSpring.dto.UserUpdateRequest;
import com.groupeisi.HelloSpring.dto.validation.PasswordRules;
import com.groupeisi.HelloSpring.entities.Role;
import com.groupeisi.HelloSpring.entities.User;
import com.groupeisi.HelloSpring.exceptions.EmailAlreadyUsedException;
import com.groupeisi.HelloSpring.exceptions.FieldValidationException;
import com.groupeisi.HelloSpring.exceptions.ResourceNotFoundException;
import com.groupeisi.HelloSpring.exceptions.UniqueEmailViolations;
import com.groupeisi.HelloSpring.repositories.UserRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
public class UserService {

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository users, PasswordEncoder passwordEncoder) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
    }

    /** Inscription publique : le serveur attribue toujours USER ; la presence de role est refusee. */
    @Transactional
    public UserResponse register(RegisterRequest request) {
        if (request.role() != null) {
            throw new FieldValidationException("Donnees invalides",
                    Map.of("role", "Le champ role est interdit lors de l'inscription"));
        }
        return UserResponse.from(createUser(request.name(), request.email(), request.password(), Role.USER));
    }

    @Transactional
    public UserResponse create(AdminCreateUserRequest request) {
        return UserResponse.from(createUser(request.name(), request.email(), request.password(), request.role()));
    }

    @Transactional(readOnly = true)
    public List<UserResponse> findAll() {
        return users.findAll(Sort.by("id")).stream().map(UserResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public UserResponse findById(Long id) {
        return UserResponse.from(getOrThrow(id));
    }

    @Transactional
    public UserResponse update(Long id, UserUpdateRequest request) {
        User user = getOrThrow(id);   // un PUT ne cree jamais une ressource absente

        // Valide avant toute modification : un password invalide laisse le compte inchange.
        if (request.isPasswordProvided()) {
            String error = PasswordRules.check(request.getPassword());
            if (error != null) {
                throw new FieldValidationException("Donnees invalides", Map.of("password", error));
            }
        }

        // L'utilisateur peut conserver son propre email ; celui d'un autre compte donne 409.
        users.findByEmail(request.getEmail())
                .filter(other -> !other.getId().equals(id))
                .ifPresent(other -> {
                    throw new EmailAlreadyUsedException();
                });

        user.setName(request.getName());
        user.setEmail(request.getEmail());
        user.setRole(request.getRole());
        if (request.isPasswordProvided()) {
            user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        }
        // Si password omis, le hachage existant est conserve.
        return UserResponse.from(saveHandlingEmailConflict(user));
    }

    @Transactional
    public void delete(Long id) {
        if (!users.existsById(id)) {
            throw new ResourceNotFoundException("Utilisateur introuvable");
        }
        users.deleteById(id);
    }

    private User createUser(String name, String email, String rawPassword, Role role) {
        if (users.existsByEmail(email)) {
            throw new EmailAlreadyUsedException();
        }
        User user = new User(name, email, passwordEncoder.encode(rawPassword), role);
        return saveHandlingEmailConflict(user);
    }

    /** Le controle prealable donne un message lisible ; la contrainte PostgreSQL couvre les ecritures concurrentes. */
    private User saveHandlingEmailConflict(User user) {
        try {
            return users.saveAndFlush(user);
        } catch (DataIntegrityViolationException e) {
            if (UniqueEmailViolations.isEmailConflict(e)) {
                throw new EmailAlreadyUsedException();
            }
            throw e;
        }
    }

    private User getOrThrow(Long id) {
        return users.findById(id).orElseThrow(() -> new ResourceNotFoundException("Utilisateur introuvable"));
    }
}
