package com.orderinventory;

import com.jayway.jsonpath.JsonPath;
import com.orderinventory.dto.UserDTO;
import com.orderinventory.services.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "app.jwt.secret=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=")
@AutoConfigureMockMvc
class SecurityApiTest {
    @Autowired private MockMvc mvc;
    @Autowired private UserService users;
    @Autowired private JdbcTemplate jdbc;

    @Test
    void bearerTokenEnforcesRolesAndCurrentAccount() throws Exception {
        String email = "security-" + UUID.randomUUID() + "@example.test";
        String password = "example-password-123";
        UserDTO.Response user = users.create(new UserDTO.Create("Security User", email, password, null, null));
        String orderCode = "security-order-" + UUID.randomUUID().toString().substring(0, 8);
        Long productId = jdbc.queryForObject(
                "INSERT INTO products (name, price, quantity) VALUES (?, 10.00, 1) RETURNING id",
                Long.class, orderCode);
        try {
            mvc.perform(get("/api/users")).andExpect(status().isUnauthorized());
            mvc.perform(get("/api/products")).andExpect(status().isOk());

            String loginJson = "{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, password);
            String body = mvc.perform(post("/api/users/login")
                            .contentType(MediaType.APPLICATION_JSON).content(loginJson))
                    .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
            String token = JsonPath.read(body, "$.data.accessToken");
            String refreshToken = JsonPath.read(body, "$.data.refreshToken");
            String bearer = "Bearer " + token;

            String refreshedBody = mvc.perform(post("/api/users/refresh")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"refreshToken\":\"%s\"}".formatted(refreshToken)))
                    .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
            String rotatedToken = JsonPath.read(refreshedBody, "$.data.refreshToken");
            mvc.perform(post("/api/users/refresh")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"refreshToken\":\"%s\"}".formatted(refreshToken)))
                    .andExpect(status().isUnauthorized());
            mvc.perform(post("/api/users/refresh")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"refreshToken\":\"%s\"}".formatted(rotatedToken)))
                    .andExpect(status().isUnauthorized());

            mvc.perform(get("/api/users").header("Authorization", bearer)).andExpect(status().isForbidden());
            mvc.perform(post("/api/products").header("Authorization", bearer))
                    .andExpect(status().isForbidden());
            mvc.perform(patch("/api/users/{id}", user.id() + 999_999)
                            .header("Authorization", bearer).contentType(MediaType.APPLICATION_JSON)
                            .content("{\"fullName\":\"Other\"}"))
                    .andExpect(status().isForbidden());
            mvc.perform(patch("/api/users/{id}", user.id())
                            .header("Authorization", bearer).contentType(MediaType.APPLICATION_JSON)
                            .content("{\"fullName\":\"Updated Name\",\"email\":\"%s\"}"
                                    .formatted(email.toUpperCase())))
                    .andExpect(status().isOk());

            String otherOrder = "{\"orderCode\":\"%s\",\"customerId\":%d,\"status\":\"PENDING\","
                    + "\"productList\":[{\"productId\":%d,\"quantity\":1}]}";
            mvc.perform(post("/api/orders").header("Authorization", bearer)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(otherOrder.formatted(orderCode, user.id() + 999_999, productId)))
                    .andExpect(status().isForbidden());
            String orderBody = mvc.perform(post("/api/orders").header("Authorization", bearer)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(otherOrder.formatted(orderCode, user.id(), productId)))
                    .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
            Integer orderId = JsonPath.read(orderBody, "$.data.id");
            mvc.perform(get("/api/orders/{id}", orderId).header("Authorization", bearer))
                    .andExpect(status().isOk());
            mvc.perform(post("/api/orders/{id}/cancel", orderId).header("Authorization", bearer))
                    .andExpect(status().isOk());

            jdbc.update("UPDATE users SET role = 'ADMIN' WHERE id = ?", user.id());
            mvc.perform(get("/api/users").header("Authorization", bearer)).andExpect(status().isOk());

            jdbc.update("UPDATE users SET status = 'INACTIVE' WHERE id = ?", user.id());
            mvc.perform(patch("/api/users/{id}", user.id())
                            .header("Authorization", bearer).contentType(MediaType.APPLICATION_JSON)
                            .content("{\"fullName\":\"Blocked\"}"))
                    .andExpect(status().isUnauthorized());
        } finally {
            jdbc.update("DELETE FROM order_items WHERE order_id IN (SELECT id FROM orders WHERE order_code = ?)", orderCode);
            jdbc.update("DELETE FROM orders WHERE order_code = ?", orderCode);
            jdbc.update("DELETE FROM products WHERE id = ?", productId);
            jdbc.update("DELETE FROM refresh_tokens WHERE user_id = ?", user.id());
            jdbc.update("DELETE FROM users WHERE id = ?", user.id());
        }
    }
}
