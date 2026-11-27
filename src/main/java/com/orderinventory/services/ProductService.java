package com.orderinventory.services;

import com.orderinventory.dto.CategoryDTO;
import com.orderinventory.dto.ProductDTO;
import com.orderinventory.models.CategoryEntity;
import com.orderinventory.models.ProductEntity;
import com.orderinventory.repositorys.CategoryRepository;
import com.orderinventory.repositorys.ProductRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

@Service
public class ProductService {
    private final ProductRepository repository;
    private final CategoryRepository categoryRepository;

    public ProductService(ProductRepository repository, CategoryRepository categoryRepository) {
        this.repository = repository;
        this.categoryRepository = categoryRepository;
    }

    @Transactional(readOnly = true)
    public List<ProductDTO.Response> getAll() {
        List<ProductEntity> results = repository.findAll();
        List<ProductDTO.Response> products = results.stream()
                .map(product -> {
                    CategoryEntity category = product.getCategory();
                    CategoryDTO.Response categoryResponse = category == null
                            ? null
                            : new CategoryDTO.Response(category.getId(), category.getName());
                    return new ProductDTO.Response(
                            product.getId(),
                            product.getName(),
                            product.getPrice(),
                            product.getQuantity(),
                            product.getDescription(),
                            product.isActive(),
                            product.getThumbnail(),
                            categoryResponse,
                            product.getCreatedAt(),
                            product.getUpdatedAt()
                    );
                }).toList();
        return products;
    }

    @Transactional(readOnly = true)
    public ProductDTO.Response getDetail(Long productId) {
        ProductEntity result = repository.findById(productId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Product is not found: " + productId
                ));
        CategoryEntity category = result.getCategory();
        CategoryDTO.Response categoryResponse = category == null
                ? null
                : new CategoryDTO.Response(category.getId(), category.getName());

        ProductDTO.Response product = new ProductDTO.Response(
                result.getId(),
                result.getName(),
                result.getPrice(),
                result.getQuantity(),
                result.getDescription(),
                result.isActive(),
                result.getThumbnail(),
                categoryResponse,
                result.getCreatedAt(),
                result.getUpdatedAt()
        );
        return product;
    }

    public ProductDTO.Response create(ProductDTO.Create request) {
        CategoryEntity categoryExist = categoryRepository.findById(request.categoryId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Category is not found: " + request.categoryId()
                ));

        ProductEntity product = new ProductEntity();
        product.setName(request.name());
        product.setPrice(request.price());
        product.setQuantity(request.quantity());
        product.setDescription(request.description());
        product.setActive(request.isActive() != null ? request.isActive() : true);

        product.setCategory(categoryExist);
        ProductEntity saved = repository.save(product);

        CategoryDTO.Response categoryResponse = categoryExist == null
                ? null
                : new CategoryDTO.Response(categoryExist.getId(), categoryExist.getName());

        return new ProductDTO.Response(
                saved.getId(),
                saved.getName(),
                saved.getPrice(),
                saved.getQuantity(),
                saved.getDescription(),
                saved.isActive(),
                saved.getThumbnail(),
                categoryResponse,
                saved.getCreatedAt(),
                saved.getUpdatedAt()
        );
    }

    @Transactional
    public ProductDTO.Response patch(ProductDTO.Update request, Long productId) {
        ProductEntity product = repository.findByIdForUpdate(productId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Product is not found: " + productId
                ));

        boolean changed = false;
        if (request.name() != null && !Objects.equals(product.getName(), request.name())) {
            product.setName(request.name());
            changed = true;
        }
        if (request.price() != null && !samePrice(product.getPrice(), request.price())) {
            product.setPrice(request.price());
            changed = true;
        }
        if (request.quantity() != null && !Objects.equals(product.getQuantity(), request.quantity())) {
            product.setQuantity(request.quantity());
            changed = true;
        }
        if (request.isActive() != null && product.isActive() != request.isActive()) {
            product.setActive(request.isActive());
            changed = true;
        }
        if (request.categoryId() != null) {
            Long currentCategoryId = product.getCategory() == null
                    ? null
                    : product.getCategory().getId();

            if (!Objects.equals(currentCategoryId, request.categoryId())) {
                CategoryEntity categoryExist = categoryRepository.findById(request.categoryId())
                        .orElseThrow(() -> new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Category is not found: " + request.categoryId()
                        ));
                product.setCategory(categoryExist);
                changed = true;
            }
        }

        if (Boolean.TRUE.equals(request.clearDescription())) {
            if (product.getDescription() != null) {
                product.setDescription(null);
                changed = true;
            }
        } else if (request.description() != null
                && !Objects.equals(product.getDescription(), request.description())) {
            product.setDescription(request.description());
            changed = true;
        }

        ProductEntity updatedProduct = changed ? repository.save(product) : product;
        CategoryEntity category = updatedProduct.getCategory();
        CategoryDTO.Response categoryResponse = category == null
                ? null
                : new CategoryDTO.Response(category.getId(), category.getName());

        return new ProductDTO.Response(
                updatedProduct.getId(),
                updatedProduct.getName(),
                updatedProduct.getPrice(),
                updatedProduct.getQuantity(),
                updatedProduct.getDescription(),
                updatedProduct.isActive(),
                updatedProduct.getThumbnail(),
                categoryResponse,
                updatedProduct.getCreatedAt(),
                updatedProduct.getUpdatedAt()
        );
    }

    @Transactional
    public ProductDTO.Response put(ProductDTO.Create request, Long productId) {
        ProductEntity product = repository.findByIdForUpdate(productId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Product is not found: " + productId
                ));

        Long currentCategoryId = product.getCategory() == null
                ? null
                : product.getCategory().getId();

        boolean active = request.isActive() != null ? request.isActive() : true;
        boolean changed = !Objects.equals(product.getName(), request.name())
                || !samePrice(product.getPrice(), request.price())
                || !Objects.equals(product.getQuantity(), request.quantity())
                || !Objects.equals(product.getDescription(), request.description())
                || !Objects.equals(currentCategoryId, request.categoryId())
                || product.isActive() != active;

        CategoryEntity categoryExist = categoryRepository.findById(request.categoryId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Category is not found: " + request.categoryId()
                ));
        CategoryDTO.Response categoryResponse = new CategoryDTO.Response(categoryExist.getId(), categoryExist.getName());

        ProductEntity updatedProduct = product;
        if (changed) {
            product.setName(request.name());
            product.setPrice(request.price());
            product.setQuantity(request.quantity());
            product.setDescription(request.description());
            product.setActive(active);
            product.setCategory(categoryExist);
            updatedProduct = repository.save(product);
        }

        return new ProductDTO.Response(
                updatedProduct.getId(),
                updatedProduct.getName(),
                updatedProduct.getPrice(),
                updatedProduct.getQuantity(),
                updatedProduct.getDescription(),
                updatedProduct.isActive(),
                updatedProduct.getThumbnail(),
                categoryResponse,
                updatedProduct.getCreatedAt(),
                updatedProduct.getUpdatedAt()
        );
    }

    public Boolean delete(Long productId) {
        ProductEntity product = repository.findById(productId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Product is not found: " + productId
                ));

        repository.delete(product);
        return true;
    }

    private boolean samePrice(BigDecimal current, BigDecimal requested) {
        return current == requested
                || current != null && requested != null && current.compareTo(requested) == 0;
    }
}
