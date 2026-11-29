package com.money.moneytrack_be.service;

import com.money.moneytrack_be.dto.request.BudgetRequest;
import com.money.moneytrack_be.dto.request.BudgetTemplateRequest;
import com.money.moneytrack_be.dto.response.BudgetTemplateResponse;
import com.money.moneytrack_be.entity.Budget;
import com.money.moneytrack_be.entity.BudgetTemplate;
import com.money.moneytrack_be.entity.User;
import com.money.moneytrack_be.enums.BudgetPeriod;
import com.money.moneytrack_be.enums.DeleteFlag;
import com.money.moneytrack_be.exception.BadRequestException;
import com.money.moneytrack_be.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BudgetTemplateServiceTest {

    @Mock BudgetTemplateRepository templateRepository;
    @Mock BudgetRepository budgetRepository;
    @Mock CategoryRepository categoryRepository;
    @Mock TransactionRepository transactionRepository;
    @Mock UserRepository userRepository;

    BudgetService budgetService;
    BudgetTemplateService templateService;

    @BeforeEach
    void setUp() {
        budgetService = new BudgetService(budgetRepository, categoryRepository, transactionRepository, userRepository);
        templateService = new BudgetTemplateService(templateRepository, budgetService);
    }

    private BudgetTemplateRequest.Item item(String name, String percent) {
        BudgetTemplateRequest.Item item = new BudgetTemplateRequest.Item();
        item.setName(name);
        item.setPercent(new BigDecimal(percent));
        item.setPeriod(BudgetPeriod.MONTHLY);
        return item;
    }

    private BudgetTemplateRequest request(BudgetTemplateRequest.Item... items) {
        BudgetTemplateRequest r = new BudgetTemplateRequest();
        r.setName("  Sinh viên ");
        r.setItems(List.of(items));
        return r;
    }

    @Test
    void createsTemplateWithOrderedItemsAndTotalPercent() {
        when(templateRepository.save(any(BudgetTemplate.class))).thenAnswer(inv -> inv.getArgument(0));

        BudgetTemplateResponse res = templateService.create(request(item("Tiền nhà", "30"), item("Ăn uống", "35.5")));

        assertThat(res.getName()).isEqualTo("Sinh viên");
        assertThat(res.isActive()).isTrue();
        assertThat(res.getTotalPercent()).isEqualByComparingTo("65.5");
        assertThat(res.getItems()).extracting(BudgetTemplateResponse.Item::getName).containsExactly("Tiền nhà", "Ăn uống");
        assertThat(res.getItems().get(0).isTotal()).isTrue();
    }

    @Test
    void rejectsTemplateAllocatingMoreThanIncome() {
        assertThatThrownBy(() -> templateService.create(request(item("A", "60"), item("B", "41"))))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("101%");
        verify(templateRepository, never()).save(any());
    }

    @Test
    void rejectsDuplicateItemNames() {
        assertThatThrownBy(() -> templateService.create(request(item("Ăn uống", "10"), item("ăn uống", "10"))))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void bulkCreateSkipsExistingAndRepeatedNames() {
        User user = User.builder().id(1L).email("a@x.com").build();
        when(userRepository.findByEmail("a@x.com")).thenReturn(Optional.of(user));
        when(budgetRepository.existsByUserAndNameIgnoreCaseAndDeleteFlag(user, "Tiền nhà", DeleteFlag.ACTIVE)).thenReturn(true);
        when(budgetRepository.existsByUserAndNameIgnoreCaseAndDeleteFlag(user, "Ăn uống", DeleteFlag.ACTIVE)).thenReturn(false);
        when(budgetRepository.save(any(Budget.class))).thenAnswer(inv -> inv.getArgument(0));
        when(transactionRepository.sumByUserAndTypeAndDeleteFlagAndDateRange(eq(user), any(), any(), any(), any()))
                .thenReturn(BigDecimal.ZERO);

        var result = budgetService.createAll("a@x.com",
                List.of(budget("Tiền nhà"), budget("Ăn uống"), budget("ĂN UỐNG")));

        assertThat(result.created()).extracting("name").containsExactly("Ăn uống");
        assertThat(result.skipped()).containsExactly("Tiền nhà", "ĂN UỐNG");
    }

    @Test
    void habitSuggestionIsTenPercentBelowAverageRoundedTo10k() {
        assertThat(BudgetSuggestionService.suggest(new BigDecimal("4234567"))).isEqualByComparingTo("3810000");
        assertThat(BudgetSuggestionService.suggest(new BigDecimal("3000"))).isEqualByComparingTo("10000");
    }

    private BudgetRequest budget(String name) {
        BudgetRequest r = new BudgetRequest();
        r.setName(name);
        r.setAmount(new BigDecimal("1000000"));
        r.setPeriod(BudgetPeriod.MONTHLY);
        return r;
    }
}
