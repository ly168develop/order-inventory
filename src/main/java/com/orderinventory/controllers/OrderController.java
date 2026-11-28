package com.orderinventory.controllers;

import com.orderinventory.common.ApiResponse;
import com.orderinventory.dto.OrderDTO;
import com.orderinventory.services.OrderService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/orders")
public class OrderController {
    private final OrderService service;

    public OrderController(OrderService service) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<OrderDTO.Response>>> get() {
        List<OrderDTO.Response> orders = service.get();

        return ResponseEntity
                .status(HttpStatus.OK)
                .body(new ApiResponse<>(
                        "Get orders successfully",
                        orders
                ));
    }

    @GetMapping("/{orderId}")
    @PreAuthorize("@access.canReadOrder(#orderId, authentication)")
    public ResponseEntity<ApiResponse<OrderDTO.Response>> getDetail(@PathVariable Long orderId) {
        OrderDTO.Response order = service.getDetail(orderId);
        return ResponseEntity
                .status(HttpStatus.OK)
                .body(new ApiResponse<>("Get order detail successfully", order));
    }

    @PostMapping
    @PreAuthorize("@access.canCreateOrder(#request, authentication)")
    public ResponseEntity<ApiResponse<OrderDTO.Response>> post(@Valid @RequestBody OrderDTO.Create request) {
        OrderDTO.Response order = service.create(request);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .location(URI.create("/api/orders/" + order.id()))
                .body(new ApiResponse<>("Order created successfully", order));
    }

    @PatchMapping("/{orderId}")
    public ResponseEntity<ApiResponse<OrderDTO.Response>> patch(
            @PathVariable Long orderId, @Valid @RequestBody OrderDTO.Update request) {
        OrderDTO.Response order = service.patch(request, orderId);
        return ResponseEntity
                .status(HttpStatus.OK)
                .body(new ApiResponse<>("Order updated successfully", order));
    }

    @PutMapping("/{orderId}")
    public ResponseEntity<ApiResponse<OrderDTO.Response>> put(
            @PathVariable Long orderId, @Valid @RequestBody OrderDTO.Create request) {
        OrderDTO.Response order = service.put(request, orderId);
        return ResponseEntity
                .status(HttpStatus.OK)
                .body(new ApiResponse<>("Order updated successfully", order));
    }

    @PostMapping("/{orderId}/cancel")
    @PreAuthorize("@access.canReadOrder(#orderId, authentication)")
    public ResponseEntity<ApiResponse<OrderDTO.Response>> cancel(@PathVariable Long orderId) {
        OrderDTO.Response order = service.cancel(orderId);
        return ResponseEntity
                .status(HttpStatus.OK)
                .body(new ApiResponse<>("Order cancelled successfully", order));
    }

    @GetMapping("/avaiable")
    public ResponseEntity<ApiResponse<List<OrderDTO.Response>>> getOrderHasProducts(){
        List<OrderDTO.Response> orders = service.getOrderHasProducts();

        return ResponseEntity
                .status(HttpStatus.OK)
                .body(new ApiResponse<>(
                        "Get orders has products successfully",
                        orders
                ));
    }
}
