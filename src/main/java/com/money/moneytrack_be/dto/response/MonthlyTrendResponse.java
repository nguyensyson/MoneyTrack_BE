package com.money.moneytrack_be.dto.response;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;

@Getter
@Builder
public class MonthlyTrendResponse {
    private int month;
    private int year;
    private BigDecimal income;
    private BigDecimal expense;
    private BigDecimal balance;
}
