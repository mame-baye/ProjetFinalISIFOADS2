package com.groupeisi.HelloSpring.unit;

import com.groupeisi.HelloSpring.security.JwtProperties;
import com.groupeisi.HelloSpring.security.JwtService;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {

    private static String randomKey(int bytes) {
        byte[] key = new byte[bytes];
        new SecureRandom().nextBytes(key);
        return Base64.getEncoder().encodeToString(key);
    }

    private static JwtService service() {
        return new JwtService(new JwtProperties(randomKey(32), 900));
    }

    private static String base64Url(String json) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(json.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void generated_token_contains_the_subject_and_is_accepted() {
        JwtService jwt = service();
        String token = jwt.generateToken(42L);
        assertThat(jwt.parseUserId(token)).contains(42L);
    }

    @Test
    void expired_token_is_refused() {
        JwtService jwt = service();
        String token = jwt.generateToken(1L, Instant.now().minusSeconds(1000), 10);
        assertThat(jwt.parseUserId(token)).isEmpty();
    }

    @Test
    void tampered_token_is_refused() {
        JwtService jwt = service();
        String token = jwt.generateToken(1L);
        String[] parts = token.split("\\.");
        String forgedPayload = base64Url("{\"sub\":\"2\",\"exp\":9999999999}");
        assertThat(jwt.parseUserId(parts[0] + "." + forgedPayload + "." + parts[2])).isEmpty();
    }

    @Test
    void token_signed_with_another_key_is_refused() {
        String token = service().generateToken(1L);
        assertThat(service().parseUserId(token)).isEmpty();
    }

    @Test
    void unsigned_token_is_refused() {
        JwtService jwt = service();
        String unsigned = base64Url("{\"alg\":\"none\"}") + "." + base64Url("{\"sub\":\"1\",\"exp\":9999999999}") + ".";
        assertThat(jwt.parseUserId(unsigned)).isEmpty();
    }

    @Test
    void malformed_tokens_are_refused() {
        JwtService jwt = service();
        assertThat(jwt.parseUserId("")).isEmpty();
        assertThat(jwt.parseUserId("abc")).isEmpty();
        assertThat(jwt.parseUserId("a.b.c")).isEmpty();
    }

    @Test
    void weak_or_invalid_key_prevents_startup() {
        assertThatThrownBy(() -> new JwtService(new JwtProperties(randomKey(16), 900)))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> new JwtService(new JwtProperties("ceci n'est pas du base64 !", 900)))
                .isInstanceOf(IllegalStateException.class);
    }
}
