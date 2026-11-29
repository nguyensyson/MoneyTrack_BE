package com.money.moneytrack_be.service;

import com.money.moneytrack_be.dto.response.BudgetAlertResponse;
import com.money.moneytrack_be.entity.Budget;
import com.money.moneytrack_be.entity.Notification;
import com.money.moneytrack_be.entity.Transaction;
import com.money.moneytrack_be.entity.User;
import com.money.moneytrack_be.enums.BudgetPeriod;
import com.money.moneytrack_be.enums.BudgetStatus;
import com.money.moneytrack_be.enums.DeleteFlag;
import com.money.moneytrack_be.enums.NotificationType;
import com.money.moneytrack_be.enums.TransactionType;
import com.money.moneytrack_be.repository.BudgetRepository;
import com.money.moneytrack_be.repository.NotificationRepository;
import com.money.moneytrack_be.repository.TransactionRepository;
import com.money.moneytrack_be.util.BudgetPeriodResolver;
import com.money.moneytrack_be.util.MoneyFormat;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Checks the budgets affected by a saved expense and raises in-app notifications when a budget reaches
 * its warning threshold or is exceeded. Each level is notified at most once per budget period.
 */
@Service
@RequiredArgsConstructor
public class BudgetAlertService {

    private static final DateTimeFormatter DAY_MONTH = DateTimeFormatter.ofPattern("dd/MM");

    private final TransactionRepository transactionRepository;
    private final BudgetRepository budgetRepository;
    private final NotificationRepository notificationRepository;
    private final BudgetService budgetService;

    /**
     * Evaluates the budgets covering the given transaction. Returns the budgets that are at WARNING or
     * EXCEEDED level for the period of the transaction date (empty for income or unaffected budgets).
     */
    @Transactional
    public List<BudgetAlertResponse> evaluate(String userEmail, Long transactionId) {
        Transaction transaction = transactionRepository.findById(transactionId).orElse(null);
        if (transaction == null
                || transaction.getDeleteFlag() != DeleteFlag.ACTIVE
                || transaction.getType() != TransactionType.EXPENSE
                || !transaction.getUser().getEmail().equals(userEmail)) {
            return List.of();
        }

        User user = transaction.getUser();
        LocalDate date = transaction.getDate();
        List<BudgetAlertResponse> alerts = new ArrayList<>();

        for (Budget budget : budgetRepository.findByUserAndDeleteFlagOrderByIdAsc(user, DeleteFlag.ACTIVE)) {
            if (!budgetService.covers(budget, transaction.getCategory())) {
                continue;
            }

            LocalDate[] range = BudgetPeriodResolver.range(budget.getPeriod(), date);
            BigDecimal spent = budgetService.computeSpent(budget, range);
            BigDecimal percent = BudgetService.percentOf(spent, budget.getAmount());
            BudgetStatus status = BudgetService.statusOf(percent, budget.getWarningThreshold());
            if (status == BudgetStatus.OK) {
                continue;
            }

            NotificationType type = status == BudgetStatus.EXCEEDED
                    ? NotificationType.BUDGET_EXCEEDED
                    : NotificationType.BUDGET_WARNING;
            String periodKey = BudgetPeriodResolver.key(budget.getPeriod(), date);
            String title = title(budget, status);
            String message = message(budget, spent, percent, status, range);

            boolean newlyTriggered = false;
            if (!notificationRepository.existsByBudgetIdAndPeriodKeyAndType(budget.getId(), periodKey, type)) {
                notificationRepository.save(Notification.builder()
                        .user(user)
                        .budget(budget)
                        .type(type)
                        .title(title)
                        .message(message)
                        .periodKey(periodKey)
                        .build());
                newlyTriggered = true;
            }

            alerts.add(BudgetAlertResponse.builder()
                    .budgetId(budget.getId())
                    .budgetName(budget.getName())
                    .period(budget.getPeriod())
                    .amount(budget.getAmount())
                    .spent(spent)
                    .percent(percent)
                    .status(status)
                    .newlyTriggered(newlyTriggered)
                    .message(message)
                    .build());
        }
        return alerts;
    }

    private String title(Budget budget, BudgetStatus status) {
        return status == BudgetStatus.EXCEEDED
                ? "Đã vượt ngân sách " + budget.getName()
                : "Sắp vượt ngân sách " + budget.getName();
    }

    private String message(Budget budget, BigDecimal spent, BigDecimal percent,
                           BudgetStatus status, LocalDate[] range) {
        String periodLabel = budget.getPeriod() == BudgetPeriod.WEEKLY
                ? "tuần " + range[0].format(DAY_MONTH) + " – " + range[1].format(DAY_MONTH)
                : "tháng " + range[0].getMonthValue() + "/" + range[0].getYear();

        if (status == BudgetStatus.EXCEEDED) {
            BigDecimal over = spent.subtract(budget.getAmount());
            return "Bạn đã chi " + MoneyFormat.vnd(spent) + " trong " + periodLabel
                    + ", vượt " + MoneyFormat.vnd(over) + " so với ngân sách "
                    + MoneyFormat.vnd(budget.getAmount()) + ".";
        }
        BigDecimal remaining = budget.getAmount().subtract(spent);
        return "Bạn đã dùng " + MoneyFormat.percent(percent) + " ngân sách " + periodLabel
                + " (" + MoneyFormat.vnd(spent) + "/" + MoneyFormat.vnd(budget.getAmount())
                + "). Còn lại " + MoneyFormat.vnd(remaining) + ".";
    }
}
