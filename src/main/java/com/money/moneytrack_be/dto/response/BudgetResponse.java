package com.money.moneytrack_be.dto.response;

import com.money.moneytrack_be.enums.BudgetPeriod;
import com.money.moneytrack_be.enums.BudgetStatus;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Getter
@Builder
public class BudgetResponse {
    private Long id;
    private String name;
    private BigDecimal amount;
    private BudgetPeriod period;
    private Integer warningThreshold;
    private boolean total;
    private List<CategoryRef> categories;

    // Progress in the period that contains the requested date
    private LocalDate periodStart;
    private LocalDate periodEnd;
    private BigDecimal spent;
    private BigDecimal remaining;
    private BigDecimal percent;
    private BudgetStatus status;
    private long daysLeft;
    /** Remaining / days left (including today); 0 when nothing is left. */
    private BigDecimal dailyAllowance;

    @Getter
    @Builder
    public static class CategoryRef {
        private Long id;
        private String name;
        private Long parentId;
        private boolean active;
    }
}
