package com.orderinventory.services;

import com.orderinventory.dto.CategoryDTO;
import com.orderinventory.models.CategoryEntity;
import com.orderinventory.repositorys.CategoryRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Objects;

@Service
public class CategoryService {
    private final CategoryRepository repository;

    public CategoryService(CategoryRepository repository) {
        this.repository = repository;
    }

    public List<CategoryDTO.ResponseDetail> getall() {
        List<CategoryEntity> results = repository.findAll();
        List<CategoryDTO.ResponseDetail> categories = results.stream()
                .map(cat -> new CategoryDTO.ResponseDetail(
                        cat.getId(),
                        cat.getName(),
                        cat.getDescription()
                )).toList();
        return categories;
    }

    public CategoryDTO.ResponseDetail getDetail(Long categoryId) {
        CategoryEntity result = repository.findById(categoryId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Category is not found: " + categoryId
                ));
        return new CategoryDTO.ResponseDetail(
                result.getId(),
                result.getName(),
                result.getDescription()
        );
    }

    public CategoryDTO.ResponseDetail create(CategoryDTO.Create request) {
        CategoryEntity category = new CategoryEntity();
        category.setName(request.name());
        category.setDescription(request.description());

        try {
            CategoryEntity saved = repository.save(category);
            return new CategoryDTO.ResponseDetail(
                    saved.getId(),
                    saved.getName(),
                    saved.getDescription()
            );
        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Name already exist"
            );
        }
    }

    public CategoryDTO.ResponseDetail patch(CategoryDTO.Update request, Long categoryId) {
        CategoryEntity category = repository.findById(categoryId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Category is not found: " + categoryId
                ));
        boolean changed = false;
        if (request.name() != null
                && !Objects.equals(category.getName(), request.name())) {
            category.setName(request.name());
            changed = true;
        }

        if (request.description() != null
                && !Objects.equals(category.getDescription(), request.description())) {
            category.setDescription(request.description());
            changed = true;
        }
        try {
            CategoryEntity categoryUpdated = changed ? repository.save(category) : category;
            return new CategoryDTO.ResponseDetail(
                    categoryUpdated.getId(),
                    categoryUpdated.getName(),
                    categoryUpdated.getDescription()
            );
        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "The name is exist"
            );
        }

    }

    public CategoryDTO.ResponseDetail put(CategoryDTO.Create request, Long categoryId) {
        CategoryEntity category = repository.findById(categoryId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Category is not found: " + categoryId
                ));

        boolean changed = !Objects.equals(category.getName(), request.name())
                || !Objects.equals(category.getDescription(), request.description());

        try {
            if (changed) {
                category.setName(request.name());
                category.setDescription(request.description());
                CategoryEntity categoryUpdated = repository.save(category);
                return new CategoryDTO.ResponseDetail(
                        categoryUpdated.getId(),
                        categoryUpdated.getName(),
                        categoryUpdated.getDescription()
                );
            }
            return new CategoryDTO.ResponseDetail(
                    category.getId(),
                    category.getName(),
                    category.getDescription()
            );
        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "The name is exist"
            );
        }
    }

    public Boolean delete(Long categoryId) {
        CategoryEntity category = repository.findById(categoryId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Category is not found: " + categoryId
                ));
        try {
            repository.delete(category);
            repository.flush();
        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Deleted is not successfully"
            );
        }

        return true;
    }

}
