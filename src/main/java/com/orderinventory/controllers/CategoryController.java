package com.orderinventory.controllers;


import com.orderinventory.common.ApiResponse;
import com.orderinventory.dto.CategoryDTO;
import com.orderinventory.services.CategoryService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/categories")
public class CategoryController {
    private final CategoryService service;

    public CategoryController(CategoryService service) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<CategoryDTO.ResponseDetail>>> list() {
        List<CategoryDTO.ResponseDetail> categories = service.getall();
        return ResponseEntity
                .status(HttpStatus.OK)
                .body(new ApiResponse<>(
                        "Get categories successfully",
                        categories
                ));
    }

    @GetMapping("/{categoryId}")
    public ResponseEntity<ApiResponse<CategoryDTO.ResponseDetail>> get(@PathVariable Long categoryId) {
        CategoryDTO.ResponseDetail categories = service.getDetail(categoryId);
        return ResponseEntity
                .status(HttpStatus.OK)
                .body(new ApiResponse<>(
                        "Get category detail successfully",
                        categories
                ));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<CategoryDTO.ResponseDetail>> post(@Valid @RequestBody CategoryDTO.Create request) {
        CategoryDTO.ResponseDetail categories = service.create(request);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(new ApiResponse<>(
                        "Create a new category successfully",
                        categories
                ));
    }

    @PatchMapping("/{categoryId}")
    public ResponseEntity<ApiResponse<CategoryDTO.ResponseDetail>> patch(@Valid @RequestBody CategoryDTO.Update request, @PathVariable Long categoryId) {
        CategoryDTO.ResponseDetail category = service.patch(request, categoryId);
        return ResponseEntity
                .status(HttpStatus.OK)
                .body(new ApiResponse<>(
                        "Category updated successfully",
                        category
                ));
    }

    @PutMapping("/{categoryId}")
    public ResponseEntity<ApiResponse<CategoryDTO.ResponseDetail>> put(@Valid @RequestBody CategoryDTO.Create request, @PathVariable Long categoryId) {
        CategoryDTO.ResponseDetail categoryUpdated = service.put(request, categoryId);
        return ResponseEntity
                .status(HttpStatus.OK)
                .body(new ApiResponse<>(
                        "Category updated successfully",
                        categoryUpdated
                ));
    }

    @DeleteMapping("/{categoryId}")
    public ResponseEntity<ApiResponse<Boolean>> delete(@PathVariable Long categoryId){
        Boolean categoryDeleted = service.delete(categoryId);
        return ResponseEntity
                .status(HttpStatus.OK)
                .body(new ApiResponse<>(
                        "Category deleted successfully",
                        categoryDeleted
                ));
    }

}
