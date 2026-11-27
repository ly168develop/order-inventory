package com.orderinventory.controllers;

import com.orderinventory.common.ApiResponse;
import com.orderinventory.dto.ProductDTO;
import com.orderinventory.services.ProductService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.net.URI;

@RestController
@RequestMapping("/api/products")
public class ProductController {
    private final ProductService service;

    public ProductController(ProductService service) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<ProductDTO.Response>>> list() {
        List<ProductDTO.Response> products = service.getAll();
        return ResponseEntity
                .status(HttpStatus.OK)
                .body(new ApiResponse<>(
                        "Get products successfully",
                        products
                ));
    }

    @GetMapping("/{productId}")
    public ResponseEntity<ApiResponse<ProductDTO.Response>> get(@PathVariable Long productId) {
        ProductDTO.Response result = service.getDetail(productId);

        return ResponseEntity
                .status(HttpStatus.OK)
                .body(new ApiResponse<>(
                        "Get product detail successfully",
                        result
                ));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<ProductDTO.Response>> post(@Valid @RequestBody ProductDTO.Create request) {
        ProductDTO.Response product = service.create(request);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .location(URI.create("/api/products/" + product.id()))
                .body(new ApiResponse<>(
                        "Product created successfully",
                        product
                ));
    }

    @PatchMapping("/{productId}")
    public ResponseEntity<ApiResponse<ProductDTO.Response>> patch(@Valid @RequestBody ProductDTO.Update request, @PathVariable Long productId) {
        ProductDTO.Response productUpdated = service.patch(request, productId);
        return ResponseEntity
                .status(HttpStatus.OK)
                .body(new ApiResponse<>(
                        "Product updated successfully",
                        productUpdated
                ));
    }

    @PutMapping("/{productId}")
    public ResponseEntity<ApiResponse<ProductDTO.Response>> put(@Valid @RequestBody ProductDTO.Create request, @PathVariable Long productId) {
        ProductDTO.Response productUpdated = service.put(request, productId);
        return ResponseEntity
                .status(HttpStatus.OK)
                .body(new ApiResponse<>(
                        "Product updated successfully",
                        productUpdated
                ));
    }

    @DeleteMapping("/{productId}")
    public ResponseEntity<ApiResponse<Boolean>> delete(@PathVariable Long productId) {
        Boolean productDeleted = service.delete(productId);
        return ResponseEntity
                .status(HttpStatus.OK)
                .body(new ApiResponse<>(
                        "Product deleted successfully",
                        productDeleted
                ));
    }
}
