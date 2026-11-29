package com.money.moneytrack_be.service;

import com.money.moneytrack_be.dto.response.BudgetAlertResponse;
import com.money.moneytrack_be.entity.Budget;
import com.money.moneytrack_be.entity.Category;
import com.money.moneytrack_be.entity.Notification;
import com.money.moneytrack_be.entity.Transaction;
import com.money.moneytrack_be.entity.User;
import com.money.moneytrack_be.enums.BudgetPeriod;
import com.money.moneytrack_be.enums.BudgetStatus;
import com.money.moneytrack_be.enums.CategoryType;
import com.money.moneytrack_be.enums.DeleteFlag;
import com.money.moneytrack_be.enums.NotificationType;
import com.money.moneytrack_be.enums.TransactionType;
import com.money.moneytrack_be.repository.BudgetRepository;
import com.money.moneytrack_be.repository.CategoryRepository;
import com.money.moneytrack_be.repository.NotificationRepository;
import com.money.moneytrack_be.repository.TransactionRepository;
import com.money.moneytrack_be.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BudgetAlertServiceTest {

    @Mock TransactionRepository transactionRepository;
    @Mock BudgetRepository budgetRepository;
    @Mock NotificationRepository notificationRepository;
    @Mock CategoryRepository categoryRepository;
    @Mock UserRepository userRepository;

    BudgetAlertService service;

    final User user = User.builder().id(1L).email("a@x.com").build();
    final Category bills = Category.builder().id(2L).name("Hoá đơn & Tiện ích").type(CategoryType.EXPENSE).build();
    final Category rent = Category.builder().id(3L).name("Thuê nhà").type(CategoryType.EXPENSE).parent(bills).build();
    final Category food = Category.builder().id(4L).name("Ăn uống").type(CategoryType.EXPENSE).build();
    final LocalDate date = LocalDate.of(2026, 11, 20);

    @BeforeEach
    void setUp() {
        BudgetService budgetService = new BudgetService(budgetRepository, categoryRepository, transactionRepository, userRepository);
        service = new BudgetAlertService(transactionRepository, budgetRepository, notificationRepository, budgetService);
    }

    private Transaction expense(Category category) {
        return Transaction.builder().id(10L).user(user).type(TransactionType.EXPENSE)
                .category(category).amount(new BigDecimal("100000")).date(date).build();
    }

    private Budget budget(long id, String amount, Category... categories) {
        return Budget.builder().id(id).user(user).name("B" + id).amount(new BigDecimal(amount))
                .period(BudgetPeriod.MONTHLY).categories(new HashSet<>(Set.of(categories))).build();
    }

    private void spentOnCategories(String spent) {
        when(transactionRepository.sumByUserAndTypeAndCategoriesAndDateRange(
                eq(user), eq(TransactionType.EXPENSE), eq(DeleteFlag.ACTIVE), anyCollection(), any(), any()))
                .thenReturn(new BigDecimal(spent));
    }

    @Test
    void parentCategoryBudgetCoversChildExpenseAndRaisesWarningOnce() {
        Budget housing = budget(5L, "5000000", bills);
        when(transactionRepository.findById(10L)).thenReturn(Optional.of(expense(rent)));
        when(budgetRepository.findByUserAndDeleteFlagOrderByIdAsc(user, DeleteFlag.ACTIVE)).thenReturn(List.of(housing));
        spentOnCategories("4200000"); // 84%
        when(notificationRepository.existsByBudgetIdAndPeriodKeyAndType(5L, "2026-11", NotificationType.BUDGET_WARNING))
                .thenReturn(false);

        List<BudgetAlertResponse> alerts = service.evaluate("a@x.com", 10L);

        assertThat(alerts).hasSize(1);
        assertThat(alerts.get(0).getStatus()).isEqualTo(BudgetStatus.WARNING);
        assertThat(alerts.get(0).isNewlyTriggered()).isTrue();
        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationRepository).save(captor.capture());
        assertThat(captor.getValue().getType()).isEqualTo(NotificationType.BUDGET_WARNING);
        assertThat(captor.getValue().getPeriodKey()).isEqualTo("2026-11");
    }

    @Test
    void exceededBudgetAlreadyNotifiedIsReportedButNotNotifiedAgain() {
        Budget housing = budget(5L, "5000000", bills);
        when(transactionRepository.findById(10L)).thenReturn(Optional.of(expense(rent)));
        when(budgetRepository.findByUserAndDeleteFlagOrderByIdAsc(user, DeleteFlag.ACTIVE)).thenReturn(List.of(housing));
        spentOnCategories("5100000");
        when(notificationRepository.existsByBudgetIdAndPeriodKeyAndType(5L, "2026-11", NotificationType.BUDGET_EXCEEDED))
                .thenReturn(true);

        List<BudgetAlertResponse> alerts = service.evaluate("a@x.com", 10L);

        assertThat(alerts).singleElement().satisfies(a -> {
            assertThat(a.getStatus()).isEqualTo(BudgetStatus.EXCEEDED);
            assertThat(a.isNewlyTriggered()).isFalse();
        });
        verify(notificationRepository, never()).save(any());
    }

    @Test
    void budgetOfOtherCategoryIsIgnored() {
        when(transactionRepository.findById(10L)).thenReturn(Optional.of(expense(food)));
        when(budgetRepository.findByUserAndDeleteFlagOrderByIdAsc(user, DeleteFlag.ACTIVE))
                .thenReturn(List.of(budget(5L, "5000000", bills)));

        assertThat(service.evaluate("a@x.com", 10L)).isEmpty();
        verify(notificationRepository, never()).save(any());
    }

    @Test
    void budgetBelowThresholdProducesNoAlert() {
        when(transactionRepository.findById(10L)).thenReturn(Optional.of(expense(food)));
        when(budgetRepository.findByUserAndDeleteFlagOrderByIdAsc(user, DeleteFlag.ACTIVE))
                .thenReturn(List.of(budget(6L, "4000000", food)));
        spentOnCategories("1000000"); // 25%

        assertThat(service.evaluate("a@x.com", 10L)).isEmpty();
    }

    @Test
    void incomeAndForeignTransactionsAreSkipped() {
        Transaction income = expense(food);
        income.setType(TransactionType.INCOME);
        when(transactionRepository.findById(10L)).thenReturn(Optional.of(income));
        assertThat(service.evaluate("a@x.com", 10L)).isEmpty();

        when(transactionRepository.findById(10L)).thenReturn(Optional.of(expense(food)));
        assertThat(service.evaluate("other@x.com", 10L)).isEmpty();
        verify(budgetRepository, never()).findByUserAndDeleteFlagOrderByIdAsc(any(), any());
    }

    @Test
    void statusThresholds() {
        assertThat(BudgetService.statusOf(new BigDecimal("79.99"), 80)).isEqualTo(BudgetStatus.OK);
        assertThat(BudgetService.statusOf(new BigDecimal("80"), 80)).isEqualTo(BudgetStatus.WARNING);
        assertThat(BudgetService.statusOf(new BigDecimal("100"), 80)).isEqualTo(BudgetStatus.EXCEEDED);
        assertThat(BudgetService.percentOf(new BigDecimal("1"), new BigDecimal("3"))).isEqualByComparingTo("33.33");
    }
}
