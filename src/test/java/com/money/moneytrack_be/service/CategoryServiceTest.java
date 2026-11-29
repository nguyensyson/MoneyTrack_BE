package com.money.moneytrack_be.service;

import com.money.moneytrack_be.dto.request.CategoryRequest;
import com.money.moneytrack_be.entity.Category;
import com.money.moneytrack_be.enums.CategoryType;
import com.money.moneytrack_be.enums.DeleteFlag;
import com.money.moneytrack_be.exception.BadRequestException;
import com.money.moneytrack_be.repository.CategoryRepository;
import com.money.moneytrack_be.repository.TransactionRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CategoryServiceTest {

    @Mock
    CategoryRepository categoryRepository;
    @Mock
    TransactionRepository transactionRepository;

    @InjectMocks
    CategoryService service;

    private static Category category(Long id, CategoryType type, Category parent) {
        return Category.builder().id(id).name("c" + id).type(type).parent(parent).deleteFlag(DeleteFlag.ACTIVE).build();
    }

    private static CategoryRequest request(CategoryType type, Long parentId) {
        CategoryRequest r = new CategoryRequest();
        r.setName("name");
        r.setType(type);
        r.setParentId(parentId);
        return r;
    }

    @Test
    void cannotBeOwnParent() {
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category(1L, CategoryType.EXPENSE, null)));

        assertThatThrownBy(() -> service.updateCategory(1L, request(CategoryType.EXPENSE, 1L)))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void subCategoryTypeMustMatchParent() {
        when(categoryRepository.findById(2L)).thenReturn(Optional.of(category(2L, CategoryType.INCOME, null)));

        assertThatThrownBy(() -> service.createCategory(request(CategoryType.EXPENSE, 2L)))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void onlyTwoLevelsAllowed() {
        Category root = category(1L, CategoryType.EXPENSE, null);
        when(categoryRepository.findById(2L)).thenReturn(Optional.of(category(2L, CategoryType.EXPENSE, root)));

        assertThatThrownBy(() -> service.createCategory(request(CategoryType.EXPENSE, 2L)))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void cannotChangeTypeWhenTransactionsExist() {
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category(1L, CategoryType.EXPENSE, null)));
        when(categoryRepository.existsByParentIdAndDeleteFlag(1L, DeleteFlag.ACTIVE)).thenReturn(false);
        when(transactionRepository.existsByCategoryIdAndDeleteFlag(1L, DeleteFlag.ACTIVE)).thenReturn(true);

        assertThatThrownBy(() -> service.updateCategory(1L, request(CategoryType.INCOME, null)))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void deletingParentAlsoDeletesChildren() {
        Category parent = category(1L, CategoryType.EXPENSE, null);
        Category child = category(2L, CategoryType.EXPENSE, parent);
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(parent));
        when(categoryRepository.findByParentIdAndDeleteFlag(1L, DeleteFlag.ACTIVE)).thenReturn(List.of(child));

        service.deleteCategory(1L);

        assertThat(parent.getDeleteFlag()).isEqualTo(DeleteFlag.DELETED);
        assertThat(child.getDeleteFlag()).isEqualTo(DeleteFlag.DELETED);
        verify(categoryRepository).saveAll(List.of(child));
    }
}
