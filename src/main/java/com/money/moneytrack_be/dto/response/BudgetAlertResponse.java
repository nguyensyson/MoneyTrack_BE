package com.money.moneytrack_be.dto.response;

import com.money.moneytrack_be.enums.BudgetPeriod;
import com.money.moneytrack_be.enums.BudgetStatus;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;

/** A budget that is at/over its warning threshold after a transaction was saved. */
@Getter
@Builder
public class BudgetAlertResponse {
    private Long budgetId;
    private String budgetName;
    private BudgetPeriod period;
    private BigDecimal amount;
    private BigDecimal spent;
    private BigDecimal percent;
    private BudgetStatus status;
    /** True when this save crossed a level for the first time in the period (a notification was created). */
    private boolean newlyTriggered;
    private String message;
}
