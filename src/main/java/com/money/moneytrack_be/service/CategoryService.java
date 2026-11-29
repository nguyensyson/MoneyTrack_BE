package com.money.moneytrack_be.service;

import com.money.moneytrack_be.dto.request.CategoryRequest;
import com.money.moneytrack_be.dto.response.CategoryResponse;
import com.money.moneytrack_be.entity.Category;
import com.money.moneytrack_be.enums.CategoryType;
import com.money.moneytrack_be.enums.DeleteFlag;
import com.money.moneytrack_be.exception.BadRequestException;
import com.money.moneytrack_be.exception.ResourceNotFoundException;
import com.money.moneytrack_be.repository.CategoryRepository;
import com.money.moneytrack_be.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Categories form a two-level tree: top-level categories and their direct children.
 * A child always has the same {@link CategoryType} as its parent.
 */
@Service
@RequiredArgsConstructor
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final TransactionRepository transactionRepository;

    @Transactional(readOnly = true)
    public List<CategoryResponse> getCategories(CategoryType type) {
        List<Category> flat = (type != null)
                ? categoryRepository.findByTypeAndDeleteFlag(type, DeleteFlag.ACTIVE)
                : categoryRepository.findByDeleteFlag(DeleteFlag.ACTIVE);

        return flat.stream()
                .filter(c -> c.getParent() == null)
                .map(parent -> toResponse(parent, flat))
                .toList();
    }

    @Transactional
    public CategoryResponse createCategory(CategoryRequest request) {
        Category parent = resolveParent(request.getParentId(), request.getType());
        Category category = Category.builder()
                .name(request.getName().trim())
                .type(request.getType())
                .parent(parent)
                .deleteFlag(DeleteFlag.ACTIVE)
                .build();
        return toSingleResponse(categoryRepository.save(category));
    }

    @Transactional
    public CategoryResponse updateCategory(Long id, CategoryRequest request) {
        Category category = getActiveCategory(id);

        if (id.equals(request.getParentId())) {
            throw new BadRequestException("A category cannot be its own parent");
        }

        boolean hasChildren = categoryRepository.existsByParentIdAndDeleteFlag(id, DeleteFlag.ACTIVE);
        if (hasChildren && request.getParentId() != null) {
            throw new BadRequestException("A category that has sub-categories cannot become a sub-category");
        }

        if (category.getType() != request.getType()) {
            if (hasChildren) {
                throw new BadRequestException("Cannot change the type of a category that has sub-categories");
            }
            if (transactionRepository.existsByCategoryIdAndDeleteFlag(id, DeleteFlag.ACTIVE)) {
                throw new BadRequestException("Cannot change the type of a category that already has transactions");
            }
        }

        category.setName(request.getName().trim());
        category.setType(request.getType());
        category.setParent(resolveParent(request.getParentId(), request.getType()));
        return toSingleResponse(categoryRepository.save(category));
    }

    /** Soft-deletes the category together with its sub-categories. */
    @Transactional
    public void deleteCategory(Long id) {
        Category category = getActiveCategory(id);

        List<Category> children = categoryRepository.findByParentIdAndDeleteFlag(id, DeleteFlag.ACTIVE);
        children.forEach(child -> child.setDeleteFlag(DeleteFlag.DELETED));
        categoryRepository.saveAll(children);

        category.setDeleteFlag(DeleteFlag.DELETED);
        categoryRepository.save(category);
    }

    private Category getActiveCategory(Long id) {
        return categoryRepository.findById(id)
                .filter(c -> c.getDeleteFlag() == DeleteFlag.ACTIVE)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found with id: " + id));
    }

    private Category resolveParent(Long parentId, CategoryType type) {
        if (parentId == null) return null;
        Category parent = categoryRepository.findById(parentId)
                .filter(c -> c.getDeleteFlag() == DeleteFlag.ACTIVE)
                .orElseThrow(() -> new ResourceNotFoundException("Parent category not found with id: " + parentId));
        if (parent.getParent() != null) {
            throw new BadRequestException("Only two levels of categories are supported");
        }
        if (parent.getType() != type) {
            throw new BadRequestException("Sub-category type must match parent type " + parent.getType());
        }
        return parent;
    }

    private CategoryResponse toSingleResponse(Category category) {
        return CategoryResponse.builder()
                .id(category.getId())
                .name(category.getName())
                .type(category.getType())
                .parentId(category.getParent() != null ? category.getParent().getId() : null)
                .children(List.of())
                .build();
    }

    private CategoryResponse toResponse(Category parent, List<Category> all) {
        List<CategoryResponse> children = all.stream()
                .filter(c -> c.getParent() != null && c.getParent().getId().equals(parent.getId()))
                .map(this::toSingleResponse)
                .toList();

        return CategoryResponse.builder()
                .id(parent.getId())
                .name(parent.getName())
                .type(parent.getType())
                .children(children)
                .build();
    }
}
