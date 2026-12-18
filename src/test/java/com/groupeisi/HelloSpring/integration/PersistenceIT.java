package com.groupeisi.HelloSpring.integration;

import com.groupeisi.HelloSpring.entities.Product;
import com.groupeisi.HelloSpring.entities.Role;
import com.groupeisi.HelloSpring.entities.User;
import com.groupeisi.HelloSpring.exceptions.UniqueEmailViolations;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Verifie, sur PostgreSQL, le mapping, l'unicite et la persistance.
 * Les doublons sont enregistres directement par le repository, en contournant le controle prealable du service.
 */
class PersistenceIT extends AbstractIntegrationTest {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void postgresql_refuses_two_identical_normalized_emails() {
        createUser("Premier", "doublon@test.example", Role.USER);

        assertThatThrownBy(() -> createUser("Second", "doublon@test.example", Role.USER))
                .isInstanceOf(DataIntegrityViolationException.class)
                .satisfies(error -> assertThat(UniqueEmailViolations.isEmailConflict(error)).isTrue());

        assertThat(userRepository.findAll().stream().filter(u -> u.getEmail().equals("doublon@test.example")))
                .hasSize(1);
    }

    @Test
    void other_database_errors_are_not_reported_as_email_conflicts() {
        User withoutName = new User(null, "autre@test.example", passwordEncoder.encode(PASSWORD), Role.USER);

        assertThatThrownBy(() -> userRepository.saveAndFlush(withoutName))
                .satisfies(error -> assertThat(UniqueEmailViolations.isEmailConflict(error)).isFalse());
    }

    @Test
    void role_is_stored_as_a_label_and_not_as_an_ordinal() {
        String stored = jdbcTemplate.queryForObject(
                "select role from users where email = ?", String.class, "admin@test.example");
        assertThat(stored).isEqualTo("ADMIN");
    }

    @Test
    void identifiers_are_generated_by_the_database() {
        assertThat(admin.getId()).isNotNull();
        assertThat(user.getId()).isNotNull().isNotEqualTo(admin.getId());
    }

    @Test
    void price_keeps_its_exact_value_after_a_round_trip() {
        Product product = new Product();
        product.setName("Clavier");
        product.setPrice(new BigDecimal("12.34"));
        Product saved = productRepository.saveAndFlush(product);

        Product reloaded = productRepository.findById(saved.getId()).orElseThrow();
        assertThat(reloaded.getPrice()).isEqualByComparingTo("12.34");
        assertThat(reloaded.getPrice().scale()).isEqualTo(2);
    }

    @Test
    void password_is_stored_hashed_with_bcrypt() {
        String hash = jdbcTemplate.queryForObject(
                "select password_hash from users where email = ?", String.class, "user@test.example");
        assertThat(hash).startsWith("$2").isNotEqualTo(PASSWORD);
        assertThat(passwordEncoder.matches(PASSWORD, hash)).isTrue();
    }
}
