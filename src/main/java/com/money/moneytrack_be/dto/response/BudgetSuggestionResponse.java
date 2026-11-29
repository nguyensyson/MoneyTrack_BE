package com.money.moneytrack_be.dto.response;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Builder
public class BudgetSuggestionResponse {

    /** Average monthly income over the months that had income (0 when there is no data). */
    private BigDecimal averageMonthlyIncome;
    /** Average monthly expense over the analysed months. */
    private BigDecimal averageMonthlyExpense;
    /** How many months the averages are based on (0-3). */
    private int monthsAnalysed;

    private List<Habit> habits;
    private List<Tip> tips;

    @Getter
    @Builder
    public static class Habit {
        private Long categoryId;
        private String categoryName;
        private BigDecimal averageSpent;
        /** ~10% below the average, rounded to 10,000₫. */
        private BigDecimal suggestedAmount;
        /** True when an active budget already includes this category. */
        private boolean coveredByBudget;
    }

    @Getter
    @Builder
    public static class Tip {
        /** INFO | WARNING */
        private String level;
        private String message;
    }
}
