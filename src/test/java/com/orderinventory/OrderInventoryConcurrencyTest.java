package com.orderinventory;

import com.orderinventory.dto.OrderDTO;
import com.orderinventory.dto.OrderItemDTO;
import com.orderinventory.services.OrderService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@SpringBootTest(properties = "app.jwt.secret=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=")
class OrderInventoryConcurrencyTest {
    @Autowired private OrderService orderService;
    @Autowired private JdbcTemplate jdbc;

    @Test
    void lastUnitCanBeOrderedOnceAndCancellationRestocksOnce() throws Exception {
        String prefix = "inventory-test-" + UUID.randomUUID().toString().substring(0, 8);
        Long productId = jdbc.queryForObject(
                "INSERT INTO products (name, price, quantity) VALUES (?, 10.00, 1) RETURNING id",
                Long.class, prefix);
        assertNotNull(productId);

        try {
            CountDownLatch start = new CountDownLatch(1);
            try (var executor = Executors.newFixedThreadPool(2)) {
                Future<Object> first = executor.submit(() -> createOrder(prefix + "-1", productId, start));
                Future<Object> second = executor.submit(() -> createOrder(prefix + "-2", productId, start));
                start.countDown();

                Object a = first.get();
                Object b = second.get();
                OrderDTO.Response winner = a instanceof OrderDTO.Response response ? response
                        : assertInstanceOf(OrderDTO.Response.class, b);
                ResponseStatusException loser = a instanceof ResponseStatusException exception ? exception
                        : assertInstanceOf(ResponseStatusException.class, b);
                assertEquals(HttpStatus.CONFLICT, loser.getStatusCode());
                assertEquals(0, quantity(productId));

                orderService.cancel(winner.id());
                assertEquals(1, quantity(productId));
                orderService.cancel(winner.id());
                assertEquals(1, quantity(productId));
            }
        } finally {
            jdbc.update("DELETE FROM order_items WHERE order_id IN (SELECT id FROM orders WHERE order_code LIKE ?)", prefix + "%");
            jdbc.update("DELETE FROM orders WHERE order_code LIKE ?", prefix + "%");
            jdbc.update("DELETE FROM products WHERE id = ?", productId);
        }
    }

    private Object createOrder(String code, Long productId, CountDownLatch start) throws InterruptedException {
        start.await();
        try {
            return orderService.create(new OrderDTO.Create(code, null, "PENDING", null, null,
                    "COD", "PENDING", null, null, List.of(new OrderItemDTO.Create(productId, 1))));
        } catch (ResponseStatusException ex) {
            return ex;
        }
    }

    private Integer quantity(Long productId) {
        return jdbc.queryForObject("SELECT quantity FROM products WHERE id = ?", Integer.class, productId);
    }
}
