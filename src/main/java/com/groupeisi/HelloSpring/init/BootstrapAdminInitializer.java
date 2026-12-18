package com.groupeisi.HelloSpring.init;

import com.groupeisi.HelloSpring.dto.AdminCreateUserRequest;
import com.groupeisi.HelloSpring.entities.Role;
import com.groupeisi.HelloSpring.exceptions.EmailAlreadyUsedException;
import com.groupeisi.HelloSpring.repositories.UserRepository;
import com.groupeisi.HelloSpring.services.UserService;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.stream.Collectors;

/**
 * Cree le premier ADMIN au demarrage, uniquement avec le profil "bootstrap" (desactive par defaut).
 * - Aucun ADMIN n'existe : le compte est cree (memes validations et meme hachage BCrypt que partout).
 * - Un ADMIN existe deja : aucun compte n'est modifie.
 * - Email deja pris alors qu'aucun ADMIN n'existe : arret avec un message explicite, sans promotion ni
 *   modification du compte existant.
 * A lancer avec UNE seule instance. Le mot de passe n'est jamais journalise.
 */
@Component
@Profile("bootstrap")
public class BootstrapAdminInitializer implements ApplicationRunner {

    private static final Logger LOG = LoggerFactory.getLogger(BootstrapAdminInitializer.class);

    private final UserService userService;
    private final UserRepository users;
    private final Validator validator;
    private final String name;
    private final String email;
    private final String password;

    public BootstrapAdminInitializer(UserService userService, UserRepository users, Validator validator,
                                     @Value("${app.bootstrap-admin.name}") String name,
                                     @Value("${app.bootstrap-admin.email}") String email,
                                     @Value("${app.bootstrap-admin.password}") String password) {
        this.userService = userService;
        this.users = users;
        this.validator = validator;
        this.name = name;
        this.email = email;
        this.password = password;
    }

    @Override
    public void run(ApplicationArguments args) {
        execute();
    }

    public void execute() {
        if (users.existsByRole(Role.ADMIN)) {
            LOG.info("Bootstrap ignore : un ADMIN existe deja, aucun compte n'a ete modifie.");
            return;
        }

        AdminCreateUserRequest request = new AdminCreateUserRequest(name, email, password, Role.ADMIN);
        Set<ConstraintViolation<AdminCreateUserRequest>> violations = validator.validate(request);
        if (!violations.isEmpty()) {
            String details = violations.stream()
                    .map(v -> v.getPropertyPath() + " : " + v.getMessage())
                    .sorted()
                    .collect(Collectors.joining(" ; "));
            throw new IllegalStateException("Initialisation du premier ADMIN impossible, donnees invalides : " + details);
        }

        try {
            userService.create(request);
            LOG.info("Premier ADMIN cree ({}). Arretez l'application, retirez le profil bootstrap et ses "
                    + "variables, puis redemarrez avec le profil tp seul.", request.email());
        } catch (EmailAlreadyUsedException e) {
            throw new IllegalStateException("Initialisation arretee : l'email " + request.email()
                    + " est deja attribue a un compte existant. Ce compte n'est ni promu ni modifie ; "
                    + "choisissez un autre email.");
        }
    }
}
