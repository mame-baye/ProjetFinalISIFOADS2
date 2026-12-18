package com.groupeisi.HelloSpring.integration;

import com.groupeisi.HelloSpring.entities.Role;
import com.groupeisi.HelloSpring.entities.User;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class SecurityIT extends AbstractIntegrationTest {

    private static String base64Url(String text) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(text.getBytes(StandardCharsets.UTF_8));
    }

    private void assertUnauthorizedJson(String authorization) throws Exception {
        send(HttpMethod.GET, "/api/products", null, authorization)
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith("application/json"))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message").isNotEmpty());
    }

    @Test
    void missing_token_returns_401_json() throws Exception {
        assertUnauthorizedJson(null);
    }

    @Test
    void malformed_token_returns_401_json() throws Exception {
        assertUnauthorizedJson("Bearer n-importe-quoi");
        assertUnauthorizedJson("Bearer a.b.c");
    }

    @Test
    void tampered_token_returns_401_json() throws Exception {
        String[] parts = jwtService.generateToken(admin.getId()).split("\\.");
        String forged = parts[0] + "." + base64Url("{\"sub\":\"" + admin.getId() + "\",\"exp\":9999999999}") + "." + parts[2];
        assertUnauthorizedJson("Bearer " + forged);
    }

    @Test
    void unsigned_token_returns_401_json() throws Exception {
        String unsigned = base64Url("{\"alg\":\"none\"}") + "."
                + base64Url("{\"sub\":\"" + admin.getId() + "\",\"exp\":9999999999}") + ".";
        assertUnauthorizedJson("Bearer " + unsigned);
    }

    @Test
    void expired_token_returns_401_json() throws Exception {
        String expired = jwtService.generateToken(admin.getId(), Instant.now().minusSeconds(1000), 10);
        assertUnauthorizedJson("Bearer " + expired);
    }

    @Test
    void user_gets_403_on_admin_routes_and_admin_gets_200() throws Exception {
        send(HttpMethod.GET, "/api/users", null, bearer(user))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
        send(HttpMethod.GET, "/api/users", null, bearer(admin)).andExpect(status().isOk());
        // Meme pour consulter son propre compte
        send(HttpMethod.GET, "/api/users/" + user.getId(), null, bearer(user)).andExpect(status().isForbidden());
    }

    @Test
    void deleted_account_gets_401_even_with_a_still_valid_token() throws Exception {
        User temporary = createUser("Temp User", "temp@test.example", Role.USER);
        String token = bearer(temporary);
        send(HttpMethod.GET, "/api/products", null, token).andExpect(status().isOk());

        userRepository.deleteById(temporary.getId());

        send(HttpMethod.GET, "/api/products", null, token).andExpect(status().isUnauthorized());
    }

    @Test
    void downgraded_admin_loses_admin_rights_on_the_next_request() throws Exception {
        User secondAdmin = createUser("Second Admin", "admin2@test.example", Role.ADMIN);
        String token = bearer(secondAdmin);
        send(HttpMethod.GET, "/api/users", null, token).andExpect(status().isOk());

        secondAdmin.setRole(Role.USER);
        userRepository.saveAndFlush(secondAdmin);

        send(HttpMethod.GET, "/api/users", null, token).andExpect(status().isForbidden());
    }

    @Test
    void api_documentation_is_public_but_business_routes_stay_protected() throws Exception {
        send(HttpMethod.GET, "/v3/api-docs", null, null)
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("bearerAuth")));
        MvcResult ui = send(HttpMethod.GET, "/swagger-ui/index.html", null, null).andReturn();
        assertThat(ui.getResponse().getStatus()).isNotIn(401, 403, 500);
        MvcResult redirect = send(HttpMethod.GET, "/swagger-ui.html", null, null).andReturn();
        assertThat(redirect.getResponse().getStatus()).isIn(200, 302);

        send(HttpMethod.GET, "/api/products", null, null).andExpect(status().isUnauthorized());
        send(HttpMethod.GET, "/api/users", null, null).andExpect(status().isUnauthorized());
    }

    @Test
    void no_server_session_and_no_cookie_are_created() throws Exception {
        MvcResult result = send(HttpMethod.GET, "/api/products", null, bearer(user))
                .andExpect(status().isOk())
                .andReturn();
        assertThat(result.getRequest().getSession(false)).isNull();
        assertThat(result.getResponse().getHeader("Set-Cookie")).isNull();
    }

    @Test
    void no_default_login_form_or_http_basic() throws Exception {
        send(HttpMethod.GET, "/login", null, null).andExpect(status().isUnauthorized());
        send(HttpMethod.GET, "/api/products", null, "Basic dXNlcjpwYXNz").andExpect(status().isUnauthorized());
    }
}
