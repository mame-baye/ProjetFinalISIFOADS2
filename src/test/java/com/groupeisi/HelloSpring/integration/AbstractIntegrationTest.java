package com.groupeisi.HelloSpring.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.groupeisi.HelloSpring.entities.Role;
import com.groupeisi.HelloSpring.entities.User;
import com.groupeisi.HelloSpring.repositories.ProductRepository;
import com.groupeisi.HelloSpring.repositories.UserRepository;
import com.groupeisi.HelloSpring.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

/**
 * Base des tests d'integration : configuration de securite reelle, PostgreSQL (base tp_rest_test, separee de la demo).
 * La cle JWT de test est generee aleatoirement a chaque execution (rien n'est code en dur).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public abstract class AbstractIntegrationTest {

    /** Mot de passe fictif des comptes de test. */
    protected static final String PASSWORD = "Passw0rd-Test";

    private static final String TEST_JWT_SECRET;

    static {
        byte[] key = new byte[32];
        new SecureRandom().nextBytes(key);
        TEST_JWT_SECRET = Base64.getEncoder().encodeToString(key);
    }

    @DynamicPropertySource
    static void jwtProperties(DynamicPropertyRegistry registry) {
        registry.add("app.jwt.secret-base64", () -> TEST_JWT_SECRET);
        registry.add("app.jwt.ttl-seconds", () -> "900");
    }

    @Autowired protected MockMvc mockMvc;
    @Autowired protected ObjectMapper objectMapper;
    @Autowired protected UserRepository userRepository;
    @Autowired protected ProductRepository productRepository;
    @Autowired protected PasswordEncoder passwordEncoder;
    @Autowired protected JwtService jwtService;

    protected User admin;
    protected User user;

    @BeforeEach
    void resetData() {
        productRepository.deleteAll();
        userRepository.deleteAll();
        admin = createUser("Admin Test", "admin@test.example", Role.ADMIN);
        user = createUser("User Test", "user@test.example", Role.USER);
    }

    protected User createUser(String name, String email, Role role) {
        return userRepository.saveAndFlush(new User(name, email, passwordEncoder.encode(PASSWORD), role));
    }

    /** En-tete Authorization pour un compte existant. */
    protected String bearer(User account) {
        return "Bearer " + jwtService.generateToken(account.getId());
    }

    protected ResultActions send(HttpMethod method, String url, String body, String authorization) throws Exception {
        MockHttpServletRequestBuilder builder = request(method, url);
        if (body != null) {
            builder.contentType(MediaType.APPLICATION_JSON).content(body);
        }
        if (authorization != null) {
            builder.header("Authorization", authorization);
        }
        return mockMvc.perform(builder);
    }

    /** Construit un corps JSON a partir de paires cle/valeur (les valeurs null sont conservees). */
    protected String json(Object... keyValues) throws Exception {
        Map<String, Object> map = new LinkedHashMap<>();
        for (int i = 0; i < keyValues.length; i += 2) {
            map.put((String) keyValues[i], keyValues[i + 1]);
        }
        return objectMapper.writeValueAsString(map);
    }
}
