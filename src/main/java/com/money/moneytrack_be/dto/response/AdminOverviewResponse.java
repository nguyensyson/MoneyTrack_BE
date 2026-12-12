package com.money.moneytrack_be.dto.response;

import lombok.Builder;
import lombok.Getter;

import java.util.List;

/** System-wide activity figures for the admin dashboard. Counts only, no per-user amounts. */
@Getter
@Builder
public class AdminOverviewResponse {
    private long newUsersThisMonth;
    /** Users with at least one active transaction this month. */
    private long activeUsersThisMonth;
    private long activeBudgets;
    private long activeBudgetTemplates;
    private long totalBudgetTemplates;

    /** One entry per month, oldest first, ending with the current month. */
    private List<MonthlyActivity> monthlyActivity;
    /** Active transaction count per type (INCOME, EXPENSE, DEBT), all time. */
    private List<TypeCount> transactionsByType;
    /** Top-level categories most used over the {@link #monthlyActivity} window. */
    private List<CategoryUsage> topCategories;
    private List<UserProfileResponse> recentUsers;

    @Getter
    @Builder
    public static class MonthlyActivity {
        private int year;
        private int month;
        private long transactions;
        private long activeUsers;
        private long newUsers;
    }

    @Getter
    @Builder
    public static class TypeCount {
        private String type;
        private long count;
    }

    @Getter
    @Builder
    public static class CategoryUsage {
        private Long categoryId;
        private String name;
        private String type;
        private long transactions;
    }
}
