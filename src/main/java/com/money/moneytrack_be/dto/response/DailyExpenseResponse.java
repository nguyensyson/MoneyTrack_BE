package com.money.moneytrack_be.dto.response;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Builder
public class DailyExpenseResponse {
    private LocalDate date;
    private BigDecimal amount;
}
