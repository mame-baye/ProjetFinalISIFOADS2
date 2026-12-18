package com.groupeisi.HelloSpring.unit;

import com.groupeisi.HelloSpring.dto.AdminCreateUserRequest;
import com.groupeisi.HelloSpring.dto.ProductRequest;
import com.groupeisi.HelloSpring.dto.RegisterRequest;
import com.groupeisi.HelloSpring.entities.Role;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

/** Cas valides, invalides et aux limites du tableau de validation (sans base ni contexte Spring). */
class ValidationRulesTest {

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void init() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void close() {
        factory.close();
    }

    private static final String VALID_PASSWORD = "Passw0rd-Test";

    private boolean validProduct(String name, String description, BigDecimal price) {
        return validator.validate(new ProductRequest(name, description, price)).isEmpty();
    }

    private boolean validUser(String name, String email, String password) {
        return validator.validate(new AdminCreateUserRequest(name, email, password, Role.USER)).isEmpty();
    }

    // ---------- noms ----------

    @Test
    void name_is_trimmed_then_checked() {
        assertThat(new ProductRequest("  Clavier  ", null, BigDecimal.ONE).name()).isEqualTo("Clavier");
        assertThat(validProduct("  ab  ", null, BigDecimal.ONE)).isTrue();   // 2 caracteres apres nettoyage
        assertThat(validProduct("a".repeat(100), null, BigDecimal.ONE)).isTrue();
        assertThat(validProduct(" " + "a".repeat(100) + " ", null, BigDecimal.ONE)).isTrue();
    }

    static java.util.stream.Stream<String> invalidNames() {
        return java.util.stream.Stream.of("", "   ", "a", " a ", "a".repeat(101), " " + "a".repeat(101) + " ");
    }

    @ParameterizedTest
    @MethodSource("invalidNames")
    void invalid_names_are_refused(String name) {
        assertThat(validProduct(name, null, BigDecimal.ONE)).isFalse();
        assertThat(validUser(name, "a@b.com", VALID_PASSWORD)).isFalse();
    }

    @Test
    void null_name_is_refused() {
        assertThat(validProduct(null, null, BigDecimal.ONE)).isFalse();
        assertThat(validUser(null, "a@b.com", VALID_PASSWORD)).isFalse();
    }

    // ---------- email ----------

    @Test
    void email_is_trimmed_and_lowercased() {
        assertThat(new RegisterRequest("Awa", "  Awa.DIOP@Example.COM ", VALID_PASSWORD, null).email())
                .isEqualTo("awa.diop@example.com");
        assertThat(validUser("Awa", "  Awa.DIOP@Example.COM ", VALID_PASSWORD)).isTrue();
    }

    @Test
    void email_of_254_characters_is_valid_and_255_is_refused() {
        String local = "a".repeat(64);
        String label = "b".repeat(63);
        String email254 = local + "@" + label + "." + label + "." + "c".repeat(61);
        assertThat(email254).hasSize(254);
        assertThat(validUser("Awa", email254, VALID_PASSWORD)).isTrue();

        String email255 = local + "@" + label + "." + label + "." + "c".repeat(62);
        assertThat(email255).hasSize(255);
        assertThat(validUser("Awa", email255, VALID_PASSWORD)).isFalse();
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   ", "sans-arobase", "a@", "@b.com", "a@b", "a b@c.com"})
    void invalid_emails_are_refused(String email) {
        assertThat(validUser("Awa", email, VALID_PASSWORD)).isFalse();
    }

    @Test
    void null_email_is_refused() {
        assertThat(validUser("Awa", null, VALID_PASSWORD)).isFalse();
    }

    // ---------- mot de passe ----------

    @Test
    void password_limits() {
        assertThat(validUser("Awa", "a@b.com", "12345678")).isTrue();
        assertThat(validUser("Awa", "a@b.com", "a".repeat(72))).isTrue();
        assertThat(validUser("Awa", "a@b.com", "        ")).isTrue();   // 8 espaces conserves
        assertThat(validUser("Awa", "a@b.com", "1234567")).isFalse();
        assertThat(validUser("Awa", "a@b.com", "a".repeat(73))).isFalse();
        assertThat(validUser("Awa", "a@b.com", null)).isFalse();
    }

    @Test
    void password_content_is_never_modified() {
        String password = "  espaces conserves  ";
        assertThat(new RegisterRequest("Awa", "a@b.com", password, null).password()).isEqualTo(password);
    }

    // ---------- description ----------

    @Test
    void description_limits() {
        assertThat(validProduct("Clavier", null, BigDecimal.ONE)).isTrue();
        assertThat(validProduct("Clavier", "", BigDecimal.ONE)).isTrue();
        assertThat(validProduct("Clavier", "d".repeat(1000), BigDecimal.ONE)).isTrue();
        assertThat(validProduct("Clavier", "d".repeat(1001), BigDecimal.ONE)).isFalse();
    }

    // ---------- prix ----------

    @ParameterizedTest
    @ValueSource(strings = {"0.01", "1", "12.34"})
    void valid_prices(String price) {
        assertThat(validProduct("Clavier", null, new BigDecimal(price))).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "0.00", "-1", "-0.01", "1.234", "1.230", "1.2300"})
    void invalid_prices(String price) {
        assertThat(validProduct("Clavier", null, new BigDecimal(price))).isFalse();
    }

    @Test
    void null_price_is_refused() {
        assertThat(validProduct("Clavier", null, null)).isFalse();
    }
}
