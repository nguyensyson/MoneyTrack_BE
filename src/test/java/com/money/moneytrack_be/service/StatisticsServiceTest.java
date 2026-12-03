package com.money.moneytrack_be.service;

import com.money.moneytrack_be.dto.response.DailyExpenseResponse;
import com.money.moneytrack_be.dto.response.MonthlyTrendResponse;
import com.money.moneytrack_be.entity.Transaction;
import com.money.moneytrack_be.entity.User;
import com.money.moneytrack_be.enums.TransactionType;
import com.money.moneytrack_be.exception.BadRequestException;
import com.money.moneytrack_be.repository.TransactionRepository;
import com.money.moneytrack_be.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StatisticsServiceTest {

    @Mock TransactionRepository transactionRepository;
    @Mock UserRepository userRepository;
    @InjectMocks StatisticsService statisticsService;

    final User user = User.builder().id(1L).email("a@x.com").build();

    @BeforeEach
    void setUp() {
        org.mockito.Mockito.lenient().when(userRepository.findByEmail("a@x.com")).thenReturn(Optional.of(user));
    }

    @Test
    void trendCrossesYearBoundaryAndFillsEmptyMonths() {
        when(transactionRepository.findByUserAndTypeAndDeleteFlagAndDateRange(
                eq(user), eq(TransactionType.INCOME), any(), eq(LocalDate.of(2025, 12, 1)), eq(LocalDate.of(2026, 2, 28))))
                .thenReturn(List.of(tx("100", LocalDate.of(2025, 12, 31)), tx("50", LocalDate.of(2025, 12, 1))));
        when(transactionRepository.findByUserAndTypeAndDeleteFlagAndDateRange(
                eq(user), eq(TransactionType.EXPENSE), any(), any(), any()))
                .thenReturn(List.of(tx("70", LocalDate.of(2026, 2, 3))));

        List<MonthlyTrendResponse> trend = statisticsService.getTrend("a@x.com", "2", 2026, 3);

        assertThat(trend).extracting(MonthlyTrendResponse::getMonth).containsExactly(12, 1, 2);
        assertThat(trend).extracting(MonthlyTrendResponse::getYear).containsExactly(2025, 2026, 2026);
        assertThat(trend.get(0).getBalance()).isEqualByComparingTo("150");
        assertThat(trend.get(1).getBalance()).isEqualByComparingTo("0");
        assertThat(trend.get(2).getBalance()).isEqualByComparingTo("-70");
    }

    @Test
    void trendRejectsOutOfRangeMonthCount() {
        assertThatThrownBy(() -> statisticsService.getTrend("a@x.com", "2", 2026, 25))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void dailyExpenseReturnsEveryDayOfTheMonth() {
        when(transactionRepository.findByUserAndTypeAndDeleteFlagAndDateRange(
                eq(user), eq(TransactionType.EXPENSE), any(), any(), any()))
                .thenReturn(List.of(tx("10", LocalDate.of(2026, 2, 5)), tx("15", LocalDate.of(2026, 2, 5))));

        List<DailyExpenseResponse> days = statisticsService.getDailyExpense("a@x.com", "2", 2026);

        assertThat(days).hasSize(28);
        assertThat(days.get(4).getAmount()).isEqualByComparingTo("25");
        assertThat(days.get(27).getAmount()).isEqualByComparingTo("0");
    }

    private static Transaction tx(String amount, LocalDate date) {
        return Transaction.builder().amount(new BigDecimal(amount)).date(date).build();
    }
}
