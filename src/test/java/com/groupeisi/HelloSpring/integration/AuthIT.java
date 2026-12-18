package com.groupeisi.HelloSpring.integration;

import com.groupeisi.HelloSpring.entities.Role;
import com.groupeisi.HelloSpring.entities.User;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AuthIT extends AbstractIntegrationTest {

    @Test
    void register_creates_a_user_with_role_user_and_normalized_values() throws Exception {
        send(HttpMethod.POST, "/api/auth/register",
                json("name", "  Awa Diop ", "email", "  AWA@Example.TEST ", "password", PASSWORD), null)
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.name").value("Awa Diop"))
                .andExpect(jsonPath("$.email").value("awa@example.test"))
                .andExpect(jsonPath("$.role").value("USER"))
                .andExpect(content().string(not(containsString("password"))))
                .andExpect(content().string(not(containsString("$2"))));

        User saved = userRepository.findByEmail("awa@example.test").orElseThrow();
        assertThat(saved.getRole()).isEqualTo(Role.USER);
        assertThat(saved.getPasswordHash()).isNotEqualTo(PASSWORD).startsWith("$2");
    }

    @Test
    void register_with_a_role_field_is_refused_and_creates_nothing() throws Exception {
        long before = userRepository.count();
        send(HttpMethod.POST, "/api/auth/register",
                json("name", "Awa Diop", "email", "awa@example.test", "password", PASSWORD, "role", "ADMIN"), null)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
        send(HttpMethod.POST, "/api/auth/register",
                json("name", "Awa Diop", "email", "awa@example.test", "password", PASSWORD, "role", null), null)
                .andExpect(status().isBadRequest());
        assertThat(userRepository.count()).isEqualTo(before);
    }

    @Test
    void register_with_an_existing_email_after_normalization_returns_409() throws Exception {
        send(HttpMethod.POST, "/api/auth/register",
                json("name", "Autre Nom", "email", "  USER@test.example ", "password", PASSWORD), null)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void register_with_invalid_data_returns_400_with_field_errors() throws Exception {
        long before = userRepository.count();
        send(HttpMethod.POST, "/api/auth/register",
                json("name", " ", "email", "pas-un-email", "password", "court"), null)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Donnees invalides"))
                .andExpect(jsonPath("$.errors.name").exists())
                .andExpect(jsonPath("$.errors.email").exists())
                .andExpect(jsonPath("$.errors.password").exists())
                .andExpect(content().string(not(containsString("court"))));
        assertThat(userRepository.count()).isEqualTo(before);
    }

    @Test
    void login_succeeds_and_returns_a_bearer_token() throws Exception {
        send(HttpMethod.POST, "/api/auth/login", json("email", "  USER@Test.Example ", "password", PASSWORD), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresIn").value(900));
    }

    @Test
    void unknown_email_and_wrong_password_give_the_same_generic_401() throws Exception {
        String unknown = send(HttpMethod.POST, "/api/auth/login",
                json("email", "inconnu@test.example", "password", PASSWORD), null)
                .andExpect(status().isUnauthorized())
                .andReturn().getResponse().getContentAsString();
        String wrong = send(HttpMethod.POST, "/api/auth/login",
                json("email", "user@test.example", "password", "mauvais-mot-de-passe"), null)
                .andExpect(status().isUnauthorized())
                .andReturn().getResponse().getContentAsString();

        assertThat(objectMapper.readTree(unknown).get("message"))
                .isEqualTo(objectMapper.readTree(wrong).get("message"));
    }

    @Test
    void login_with_a_malformed_body_returns_400() throws Exception {
        send(HttpMethod.POST, "/api/auth/login", "{ ceci n'est pas du json", null)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
        send(HttpMethod.POST, "/api/auth/login", json("email", "user@test.example"), null)
                .andExpect(status().isBadRequest());
    }
}
