package com.money.moneytrack_be.dto.response;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class AdminStatsResponse {
    private long totalUsers;
    private long totalTransactions;
    private long transactionsThisMonth;
    /** Number of active top-level categories. */
    private long totalCategories;
}
