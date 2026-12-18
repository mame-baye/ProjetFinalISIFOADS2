package com.groupeisi.HelloSpring.integration;

import com.groupeisi.HelloSpring.entities.Role;
import com.groupeisi.HelloSpring.entities.User;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpMethod;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class UserIT extends AbstractIntegrationTest {

    private String login(String email, String password) throws Exception {
        return send(HttpMethod.POST, "/api/auth/login", json("email", email, "password", password), null)
                .andReturn().getResponse().getContentAsString();
    }

    private int loginStatus(String email, String password) throws Exception {
        return send(HttpMethod.POST, "/api/auth/login", json("email", email, "password", password), null)
                .andReturn().getResponse().getStatus();
    }

    @Test
    void admin_can_create_read_update_and_delete_a_user() throws Exception {
        String adminToken = bearer(admin);

        String created = send(HttpMethod.POST, "/api/users",
                json("name", " Moussa Fall ", "email", "Moussa@Example.TEST", "password", PASSWORD, "role", "ADMIN"),
                adminToken)
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.email").value("moussa@example.test"))
                .andExpect(jsonPath("$.role").value("ADMIN"))
                .andExpect(content().string(not(containsString("password"))))
                .andReturn().getResponse().getContentAsString();
        long id = objectMapper.readTree(created).get("id").asLong();

        send(HttpMethod.GET, "/api/users", null, adminToken)
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("password"))))
                .andExpect(content().string(not(containsString("$2"))));
        send(HttpMethod.GET, "/api/users/" + id, null, adminToken)
                .andExpect(status().isOk()).andExpect(jsonPath("$.name").value("Moussa Fall"));

        send(HttpMethod.PUT, "/api/users/" + id,
                json("name", "Moussa F", "email", "moussa@example.test", "role", "USER"), adminToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Moussa F"))
                .andExpect(jsonPath("$.role").value("USER"));

        send(HttpMethod.DELETE, "/api/users/" + id, null, adminToken).andExpect(status().isNoContent());
        send(HttpMethod.GET, "/api/users/" + id, null, adminToken).andExpect(status().isNotFound());
        send(HttpMethod.DELETE, "/api/users/" + id, null, adminToken).andExpect(status().isNotFound());
    }

    @Test
    void admin_may_create_both_roles_and_unknown_or_missing_roles_are_refused() throws Exception {
        String adminToken = bearer(admin);
        send(HttpMethod.POST, "/api/users",
                json("name", "Simple User", "email", "simple@example.test", "password", PASSWORD, "role", "USER"), adminToken)
                .andExpect(status().isCreated());

        long before = userRepository.count();
        send(HttpMethod.POST, "/api/users",
                json("name", "Role Inconnu", "email", "inconnu@example.test", "password", PASSWORD, "role", "SUPER"), adminToken)
                .andExpect(status().isBadRequest());
        send(HttpMethod.POST, "/api/users",
                json("name", "Sans Role", "email", "sansrole@example.test", "password", PASSWORD), adminToken)
                .andExpect(status().isBadRequest());
        send(HttpMethod.PUT, "/api/users/" + user.getId(),
                json("name", "User Test", "email", "user@test.example", "role", "SUPER"), adminToken)
                .andExpect(status().isBadRequest());
        send(HttpMethod.PUT, "/api/users/" + user.getId(),
                json("name", "User Test", "email", "user@test.example"), adminToken)
                .andExpect(status().isBadRequest());
        assertThat(userRepository.count()).isEqualTo(before);
        assertThat(userRepository.findById(user.getId()).orElseThrow().getRole()).isEqualTo(Role.USER);
    }

    @Test
    void email_conflicts_return_409_on_create_and_update_even_after_normalization() throws Exception {
        String adminToken = bearer(admin);

        send(HttpMethod.POST, "/api/users",
                json("name", "Doublon", "email", "  USER@TEST.EXAMPLE ", "password", PASSWORD, "role", "USER"), adminToken)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        send(HttpMethod.PUT, "/api/users/" + user.getId(),
                json("name", "User Test", "email", "ADMIN@test.example", "role", "USER"), adminToken)
                .andExpect(status().isConflict());
        assertThat(userRepository.findById(user.getId()).orElseThrow().getEmail()).isEqualTo("user@test.example");
    }

    @Test
    void a_user_can_keep_their_own_email_on_update() throws Exception {
        send(HttpMethod.PUT, "/api/users/" + user.getId(),
                json("name", "Nouveau Nom", "email", "  USER@test.example ", "role", "USER"), bearer(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("user@test.example"))
                .andExpect(jsonPath("$.name").value("Nouveau Nom"));
    }

    @Test
    void omitted_password_keeps_the_existing_hash_and_the_old_password_still_works() throws Exception {
        String hashBefore = userRepository.findById(user.getId()).orElseThrow().getPasswordHash();

        send(HttpMethod.PUT, "/api/users/" + user.getId(),
                json("name", "Nom Modifie", "email", "user@test.example", "role", "USER"), bearer(admin))
                .andExpect(status().isOk());

        assertThat(userRepository.findById(user.getId()).orElseThrow().getPasswordHash()).isEqualTo(hashBefore);
        assertThat(loginStatus("user@test.example", PASSWORD)).isEqualTo(200);
    }

    @Test
    void password_change_enables_the_new_value_and_refuses_the_old_one() throws Exception {
        String newPassword = "Nouveau-Passw0rd";
        send(HttpMethod.PUT, "/api/users/" + user.getId(),
                json("name", "User Test", "email", "user@test.example", "role", "USER", "password", newPassword),
                bearer(admin))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("password"))));

        assertThat(loginStatus("user@test.example", newPassword)).isEqualTo(200);
        assertThat(loginStatus("user@test.example", PASSWORD)).isEqualTo(401);
    }

    @ParameterizedTest
    @ValueSource(strings = {"null", "\"1234567\"", "\"\""})
    void invalid_password_on_put_returns_400_and_leaves_the_account_unchanged(String passwordLiteral) throws Exception {
        String hashBefore = userRepository.findById(user.getId()).orElseThrow().getPasswordHash();

        String body = "{\"name\":\"Autre Nom\",\"email\":\"user@test.example\",\"role\":\"USER\",\"password\":"
                + passwordLiteral + "}";
        send(HttpMethod.PUT, "/api/users/" + user.getId(), body, bearer(admin))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.password").exists());

        User unchanged = userRepository.findById(user.getId()).orElseThrow();
        assertThat(unchanged.getPasswordHash()).isEqualTo(hashBefore);
        assertThat(unchanged.getName()).isEqualTo("User Test");
    }

    @Test
    void password_limits_on_creation() throws Exception {
        String adminToken = bearer(admin);
        send(HttpMethod.POST, "/api/users",
                json("name", "Limite Bas", "email", "bas@example.test", "password", "12345678", "role", "USER"), adminToken)
                .andExpect(status().isCreated());
        send(HttpMethod.POST, "/api/users",
                json("name", "Limite Haut", "email", "haut@example.test", "password", "a".repeat(72), "role", "USER"), adminToken)
                .andExpect(status().isCreated());
        send(HttpMethod.POST, "/api/users",
                json("name", "Espaces", "email", "espaces@example.test", "password", "        ", "role", "USER"), adminToken)
                .andExpect(status().isCreated());
        assertThat(loginStatus("espaces@example.test", "        ")).isEqualTo(200);   // contenu conserve

        long before = userRepository.count();
        send(HttpMethod.POST, "/api/users",
                json("name", "Trop Court", "email", "court@example.test", "password", "1234567", "role", "USER"), adminToken)
                .andExpect(status().isBadRequest());
        send(HttpMethod.POST, "/api/users",
                json("name", "Trop Long", "email", "long@example.test", "password", "a".repeat(73), "role", "USER"), adminToken)
                .andExpect(status().isBadRequest());
        send(HttpMethod.POST, "/api/users",
                json("name", "Sans Mdp", "email", "sansmdp@example.test", "role", "USER"), adminToken)
                .andExpect(status().isBadRequest());
        assertThat(userRepository.count()).isEqualTo(before);
    }

    @Test
    void absent_user_returns_404_and_malformed_id_returns_400() throws Exception {
        String adminToken = bearer(admin);
        send(HttpMethod.GET, "/api/users/999999", null, adminToken).andExpect(status().isNotFound());
        send(HttpMethod.PUT, "/api/users/999999",
                json("name", "Nom Valide", "email", "x@example.test", "role", "USER"), adminToken)
                .andExpect(status().isNotFound());
        send(HttpMethod.GET, "/api/users/abc", null, adminToken).andExpect(status().isBadRequest());
    }

    @Test
    void deleting_a_user_invalidates_their_token_and_login() throws Exception {
        String userToken = bearer(user);
        send(HttpMethod.GET, "/api/products", null, userToken).andExpect(status().isOk());

        send(HttpMethod.DELETE, "/api/users/" + user.getId(), null, bearer(admin)).andExpect(status().isNoContent());

        send(HttpMethod.GET, "/api/products", null, userToken).andExpect(status().isUnauthorized());
        assertThat(loginStatus("user@test.example", PASSWORD)).isEqualTo(401);
    }

    @Test
    void changing_a_role_through_the_api_applies_to_an_already_issued_token() throws Exception {
        User secondAdmin = createUser("Second Admin", "admin2@test.example", Role.ADMIN);
        String token = bearer(secondAdmin);

        send(HttpMethod.PUT, "/api/users/" + secondAdmin.getId(),
                json("name", "Second Admin", "email", "admin2@test.example", "role", "USER"), bearer(admin))
                .andExpect(status().isOk());

        send(HttpMethod.GET, "/api/users", null, token).andExpect(status().isForbidden());
        send(HttpMethod.GET, "/api/products", null, token).andExpect(status().isOk());
    }
}
