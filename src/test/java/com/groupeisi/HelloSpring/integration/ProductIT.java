package com.groupeisi.HelloSpring.integration;

import com.groupeisi.HelloSpring.entities.Product;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpMethod;

import java.math.BigDecimal;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ProductIT extends AbstractIntegrationTest {

    private Product saveProduct(String name, String price) {
        Product product = new Product();
        product.setName(name);
        product.setPrice(new BigDecimal(price));
        return productRepository.saveAndFlush(product);
    }

    @Test
    void admin_can_create_read_update_and_delete_a_product() throws Exception {
        String adminToken = bearer(admin);

        String created = send(HttpMethod.POST, "/api/products",
                json("name", "  Clavier  ", "description", "Clavier AZERTY", "price", 12.34), adminToken)
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.name").value("Clavier"))
                .andExpect(jsonPath("$.price").value(12.34))
                .andReturn().getResponse().getContentAsString();
        long id = objectMapper.readTree(created).get("id").asLong();

        send(HttpMethod.GET, "/api/products", null, adminToken)
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)));
        send(HttpMethod.GET, "/api/products/" + id, null, adminToken)
                .andExpect(status().isOk()).andExpect(jsonPath("$.name").value("Clavier"));

        send(HttpMethod.PUT, "/api/products/" + id, json("name", "Souris", "price", 5), adminToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Souris"))
                .andExpect(jsonPath("$.description").doesNotExist());   // description absente : acceptee

        send(HttpMethod.DELETE, "/api/products/" + id, null, adminToken)
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        send(HttpMethod.GET, "/api/products/" + id, null, adminToken).andExpect(status().isNotFound());
        send(HttpMethod.DELETE, "/api/products/" + id, null, adminToken).andExpect(status().isNotFound());
    }

    @Test
    void empty_list_returns_200_and_an_empty_array() throws Exception {
        send(HttpMethod.GET, "/api/products", null, bearer(user))
                .andExpect(status().isOk()).andExpect(content().json("[]"));
    }

    @Test
    void user_can_read_but_every_write_returns_403_without_changing_the_database() throws Exception {
        Product existing = saveProduct("Ecran", "99.99");
        String userToken = bearer(user);

        send(HttpMethod.GET, "/api/products", null, userToken).andExpect(status().isOk());
        send(HttpMethod.GET, "/api/products/" + existing.getId(), null, userToken).andExpect(status().isOk());

        send(HttpMethod.POST, "/api/products", json("name", "Nouveau", "price", 1), userToken)
                .andExpect(status().isForbidden());
        send(HttpMethod.PUT, "/api/products/" + existing.getId(), json("name", "Modifie", "price", 2), userToken)
                .andExpect(status().isForbidden());
        send(HttpMethod.DELETE, "/api/products/" + existing.getId(), null, userToken)
                .andExpect(status().isForbidden());

        assertThat(productRepository.count()).isEqualTo(1);
        Product unchanged = productRepository.findById(existing.getId()).orElseThrow();
        assertThat(unchanged.getName()).isEqualTo("Ecran");
        assertThat(unchanged.getPrice()).isEqualByComparingTo("99.99");
    }

    @Test
    void absent_id_returns_404_and_malformed_id_returns_400() throws Exception {
        String adminToken = bearer(admin);
        send(HttpMethod.GET, "/api/products/999999", null, adminToken).andExpect(status().isNotFound());
        send(HttpMethod.PUT, "/api/products/999999", json("name", "Souris", "price", 5), adminToken)
                .andExpect(status().isNotFound());
        send(HttpMethod.DELETE, "/api/products/999999", null, adminToken).andExpect(status().isNotFound());
        assertThat(productRepository.count()).isZero();   // un PUT ne cree jamais

        send(HttpMethod.GET, "/api/products/abc", null, adminToken)
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.status").value(400));
        send(HttpMethod.PUT, "/api/products/abc", json("name", "Souris", "price", 5), adminToken)
                .andExpect(status().isBadRequest());
        send(HttpMethod.DELETE, "/api/products/abc", null, adminToken).andExpect(status().isBadRequest());
    }

    @Test
    void malformed_json_returns_400() throws Exception {
        send(HttpMethod.POST, "/api/products", "{ pas du json", bearer(admin))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").isNotEmpty());
        assertThat(productRepository.count()).isZero();
    }

    // ---------- prix ----------

    @ParameterizedTest
    @ValueSource(strings = {"0.01", "1", "12.34"})
    void valid_prices_are_stored_exactly(String price) throws Exception {
        send(HttpMethod.POST, "/api/products", "{\"name\":\"Clavier\",\"price\":" + price + "}", bearer(admin))
                .andExpect(status().isCreated());
        Product stored = productRepository.findAll().get(0);
        assertThat(stored.getPrice()).isEqualByComparingTo(price);
    }

    @ParameterizedTest
    @ValueSource(strings = {"null", "0", "-1", "1.234", "1.230", "\"abc\""})
    void invalid_prices_return_400_and_change_nothing(String price) throws Exception {
        send(HttpMethod.POST, "/api/products", "{\"name\":\"Clavier\",\"price\":" + price + "}", bearer(admin))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
        assertThat(productRepository.count()).isZero();
    }

    @Test
    void absent_price_returns_400_with_a_field_error() throws Exception {
        send(HttpMethod.POST, "/api/products", json("name", "Clavier"), bearer(admin))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.price").exists());
    }

    // ---------- noms et description ----------

    static Stream<String> invalidNames() {
        return Stream.of("", "   ", "a", " a ", "a".repeat(101), " " + "a".repeat(101) + " ");
    }

    @ParameterizedTest
    @MethodSource("invalidNames")
    void invalid_names_return_400(String name) throws Exception {
        send(HttpMethod.POST, "/api/products", json("name", name, "price", 1), bearer(admin))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.name").exists());
        assertThat(productRepository.count()).isZero();
    }

    @Test
    void absent_and_null_names_return_400() throws Exception {
        send(HttpMethod.POST, "/api/products", json("price", 1), bearer(admin)).andExpect(status().isBadRequest());
        send(HttpMethod.POST, "/api/products", json("name", null, "price", 1), bearer(admin))
                .andExpect(status().isBadRequest());
    }

    @Test
    void name_and_description_limits() throws Exception {
        String adminToken = bearer(admin);
        send(HttpMethod.POST, "/api/products", json("name", "ab", "price", 1), adminToken).andExpect(status().isCreated());
        send(HttpMethod.POST, "/api/products", json("name", "a".repeat(100), "price", 1, "description", "d".repeat(1000)),
                adminToken).andExpect(status().isCreated());
        send(HttpMethod.POST, "/api/products", json("name", "Clavier", "price", 1, "description", ""), adminToken)
                .andExpect(status().isCreated());
        send(HttpMethod.POST, "/api/products", json("name", "Clavier", "price", 1, "description", null), adminToken)
                .andExpect(status().isCreated());
        long before = productRepository.count();

        send(HttpMethod.POST, "/api/products", json("name", "Clavier", "price", 1, "description", "d".repeat(1001)),
                adminToken)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.description").exists());
        assertThat(productRepository.count()).isEqualTo(before);
    }

    @Test
    void invalid_put_leaves_the_product_unchanged() throws Exception {
        Product existing = saveProduct("Ecran", "99.99");
        send(HttpMethod.PUT, "/api/products/" + existing.getId(), json("name", "Ecran 2", "price", -5), bearer(admin))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("\"status\":400")));
        Product unchanged = productRepository.findById(existing.getId()).orElseThrow();
        assertThat(unchanged.getName()).isEqualTo("Ecran");
        assertThat(unchanged.getPrice()).isEqualByComparingTo("99.99");
    }

    @Test
    void client_cannot_choose_the_identifier() throws Exception {
        String created = send(HttpMethod.POST, "/api/products", json("id", 777, "name", "Clavier", "price", 1), bearer(admin))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        assertThat(objectMapper.readTree(created).get("id").asLong()).isNotEqualTo(777L);
    }
}
