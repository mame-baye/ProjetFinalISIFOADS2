package com.groupeisi.HelloSpring.unit;

import com.groupeisi.HelloSpring.dto.validation.PasswordRules;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PasswordRulesTest {

    @Test
    void accepts_8_to_72_characters() {
        assertThat(PasswordRules.check("12345678")).isNull();
        assertThat(PasswordRules.check("a".repeat(72))).isNull();
    }

    @Test
    void refuses_null_too_short_and_too_long() {
        assertThat(PasswordRules.check(null)).isNotNull();
        assertThat(PasswordRules.check("1234567")).isNotNull();
        assertThat(PasswordRules.check("a".repeat(73))).isNotNull();
    }

    @Test
    void error_messages_never_contain_the_password() {
        String secret = "court";
        assertThat(PasswordRules.check(secret)).doesNotContain(secret);
    }

    @Test
    void refuses_more_than_72_utf8_bytes_even_when_under_72_characters() {
        // 40 caracteres de 2 octets = 80 octets : BCrypt ne les supporterait pas.
        assertThat(PasswordRules.check("é".repeat(40))).isNotNull();
    }
}
