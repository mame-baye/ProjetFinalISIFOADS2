package com.groupeisi.HelloSpring.integration;

import com.groupeisi.HelloSpring.entities.Role;
import com.groupeisi.HelloSpring.entities.User;
import com.groupeisi.HelloSpring.init.BootstrapAdminInitializer;
import com.groupeisi.HelloSpring.services.UserService;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Le composant est instancie a la main : le profil bootstrap n'est pas actif pendant les tests. */
class BootstrapAdminInitializerIT extends AbstractIntegrationTest {

    @Autowired
    private UserService userService;
    @Autowired
    private Validator validator;

    private BootstrapAdminInitializer initializer(String name, String email, String password) {
        return new BootstrapAdminInitializer(userService, userRepository, validator, name, email, password);
    }

    @Test
    void creates_the_first_admin_when_none_exists() {
        userRepository.deleteAll();

        initializer("  Premier Admin ", "  Premier@Example.TEST ", PASSWORD).execute();

        User created = userRepository.findByEmail("premier@example.test").orElseThrow();
        assertThat(created.getRole()).isEqualTo(Role.ADMIN);
        assertThat(created.getName()).isEqualTo("Premier Admin");
        assertThat(passwordEncoder.matches(PASSWORD, created.getPasswordHash())).isTrue();
    }

    @Test
    void changes_nothing_when_an_admin_already_exists() {
        long countBefore = userRepository.count();
        String adminHash = userRepository.findById(admin.getId()).orElseThrow().getPasswordHash();

        initializer("Autre Admin", "autre@example.test", PASSWORD).execute();

        assertThat(userRepository.count()).isEqualTo(countBefore);
        assertThat(userRepository.findByEmail("autre@example.test")).isEmpty();
        assertThat(userRepository.findById(admin.getId()).orElseThrow().getPasswordHash()).isEqualTo(adminHash);
    }

    @Test
    void refuses_an_email_already_used_without_promoting_or_modifying_the_account() {
        userRepository.delete(admin);   // plus aucun ADMIN, mais l'USER existe
        String hashBefore = userRepository.findById(user.getId()).orElseThrow().getPasswordHash();

        assertThatThrownBy(() -> initializer("Admin Candidat", "user@test.example", "Autre-Passw0rd").execute())
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("deja attribue")
                .hasMessageNotContaining("Autre-Passw0rd");

        User unchanged = userRepository.findById(user.getId()).orElseThrow();
        assertThat(unchanged.getRole()).isEqualTo(Role.USER);
        assertThat(unchanged.getPasswordHash()).isEqualTo(hashBefore);
        assertThat(unchanged.getName()).isEqualTo("User Test");
    }

    @Test
    void applies_the_same_validations_as_other_creations_without_leaking_the_password() {
        userRepository.deleteAll();

        assertThatThrownBy(() -> initializer("Admin", "pas-un-email", "court").execute())
                .isInstanceOf(IllegalStateException.class)
                .hasMessageNotContaining("court");
        assertThat(userRepository.count()).isZero();
    }
}
