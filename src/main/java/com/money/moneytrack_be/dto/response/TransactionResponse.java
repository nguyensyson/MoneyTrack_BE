package com.money.moneytrack_be.dto.response;

import com.money.moneytrack_be.entity.Transaction;
import com.money.moneytrack_be.enums.TransactionType;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Getter
@Builder
public class TransactionResponse {

    private Long id;
    private BigDecimal amount;
    private TransactionType type;
    private Long categoryId;
    private String categoryName;
    private String description;
    private LocalDate date;
    /** Budgets at WARNING/EXCEEDED after this save (only set on create/update). */
    private List<BudgetAlertResponse> budgetAlerts;

    public static TransactionResponse from(Transaction t) {
        return from(t, null);
    }

    public static TransactionResponse from(Transaction t, List<BudgetAlertResponse> budgetAlerts) {
        return TransactionResponse.builder()
                .id(t.getId())
                .amount(t.getAmount())
                .type(t.getType())
                .categoryId(t.getCategory().getId())
                .categoryName(t.getCategory().getName())
                .description(t.getDescription())
                .date(t.getDate())
                .budgetAlerts(budgetAlerts)
                .build();
    }
}
