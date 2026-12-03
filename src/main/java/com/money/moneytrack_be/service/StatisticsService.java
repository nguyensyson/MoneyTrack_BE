package com.money.moneytrack_be.service;

import com.money.moneytrack_be.dto.response.DailyExpenseResponse;
import com.money.moneytrack_be.dto.response.ExpenseByCategoryResponse;
import com.money.moneytrack_be.dto.response.MonthlyTrendResponse;
import com.money.moneytrack_be.dto.response.SummaryResponse;
import com.money.moneytrack_be.entity.Category;
import com.money.moneytrack_be.entity.Transaction;
import com.money.moneytrack_be.entity.User;
import com.money.moneytrack_be.enums.DeleteFlag;
import com.money.moneytrack_be.enums.TransactionType;
import com.money.moneytrack_be.exception.BadRequestException;
import com.money.moneytrack_be.exception.ResourceNotFoundException;
import com.money.moneytrack_be.repository.TransactionRepository;
import com.money.moneytrack_be.repository.UserRepository;
import com.money.moneytrack_be.util.PeriodResolver;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class StatisticsService {

    private final TransactionRepository transactionRepository;
    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public SummaryResponse getSummary(String userEmail, String month, Integer year) {
        User user = getUser(userEmail);
        LocalDate[] range = PeriodResolver.toRange(PeriodResolver.resolve(month, year));

        BigDecimal totalIncome = transactionRepository.sumByUserAndTypeAndDeleteFlagAndDateRange(
                user, TransactionType.INCOME, DeleteFlag.ACTIVE, range[0], range[1]);
        BigDecimal totalExpense = transactionRepository.sumByUserAndTypeAndDeleteFlagAndDateRange(
                user, TransactionType.EXPENSE, DeleteFlag.ACTIVE, range[0], range[1]);

        totalIncome = totalIncome != null ? totalIncome : BigDecimal.ZERO;
        totalExpense = totalExpense != null ? totalExpense : BigDecimal.ZERO;

        return SummaryResponse.builder()
                .totalIncome(totalIncome)
                .totalExpense(totalExpense)
                .balance(totalIncome.subtract(totalExpense))
                .build();
    }

    @Transactional(readOnly = true)
    public List<ExpenseByCategoryResponse> getExpenseByCategory(String userEmail, String month, Integer year) {
        return getByCategory(userEmail, TransactionType.EXPENSE, month, year);
    }

    @Transactional(readOnly = true)
    public List<ExpenseByCategoryResponse> getIncomeByCategory(String userEmail, String month, Integer year) {
        return getByCategory(userEmail, TransactionType.INCOME, month, year);
    }

    /** Income, expense and balance of the {@code months} months ending at the requested month, oldest first. */
    @Transactional(readOnly = true)
    public List<MonthlyTrendResponse> getTrend(String userEmail, String month, Integer year, int months) {
        if (months < 2 || months > 24) {
            throw new BadRequestException("months must be between 2 and 24");
        }
        User user = getUser(userEmail);
        YearMonth end = PeriodResolver.resolve(month, year);
        YearMonth start = end.minusMonths(months - 1L);

        Map<YearMonth, BigDecimal> income = sumByMonth(user, TransactionType.INCOME, start, end);
        Map<YearMonth, BigDecimal> expense = sumByMonth(user, TransactionType.EXPENSE, start, end);

        List<MonthlyTrendResponse> result = new ArrayList<>();
        for (YearMonth ym = start; !ym.isAfter(end); ym = ym.plusMonths(1)) {
            BigDecimal in = income.getOrDefault(ym, BigDecimal.ZERO);
            BigDecimal out = expense.getOrDefault(ym, BigDecimal.ZERO);
            result.add(MonthlyTrendResponse.builder()
                    .month(ym.getMonthValue())
                    .year(ym.getYear())
                    .income(in)
                    .expense(out)
                    .balance(in.subtract(out))
                    .build());
        }
        return result;
    }

    /** Expense of every day in the month, including days without any transaction. */
    @Transactional(readOnly = true)
    public List<DailyExpenseResponse> getDailyExpense(String userEmail, String month, Integer year) {
        User user = getUser(userEmail);
        LocalDate[] range = PeriodResolver.toRange(PeriodResolver.resolve(month, year));

        Map<LocalDate, BigDecimal> totals = new HashMap<>();
        for (Transaction t : transactionRepository.findByUserAndTypeAndDeleteFlagAndDateRange(
                user, TransactionType.EXPENSE, DeleteFlag.ACTIVE, range[0], range[1])) {
            totals.merge(t.getDate(), t.getAmount(), BigDecimal::add);
        }

        return range[0].datesUntil(range[1].plusDays(1))
                .map(date -> DailyExpenseResponse.builder()
                        .date(date)
                        .amount(totals.getOrDefault(date, BigDecimal.ZERO))
                        .build())
                .toList();
    }

    private Map<YearMonth, BigDecimal> sumByMonth(User user, TransactionType type, YearMonth start, YearMonth end) {
        Map<YearMonth, BigDecimal> totals = new HashMap<>();
        for (Transaction t : transactionRepository.findByUserAndTypeAndDeleteFlagAndDateRange(
                user, type, DeleteFlag.ACTIVE, start.atDay(1), end.atEndOfMonth())) {
            totals.merge(YearMonth.from(t.getDate()), t.getAmount(), BigDecimal::add);
        }
        return totals;
    }

    private List<ExpenseByCategoryResponse> getByCategory(String userEmail, TransactionType type,
                                                          String month, Integer year) {
        User user = getUser(userEmail);
        LocalDate[] range = PeriodResolver.toRange(PeriodResolver.resolve(month, year));

        List<Transaction> transactions = transactionRepository.findByUserAndTypeAndDeleteFlagAndDateRange(
                user, type, DeleteFlag.ACTIVE, range[0], range[1]);

        if (transactions.isEmpty()) {
            return List.of();
        }

        // Group amounts by top-level category id
        Map<Long, String> names = new LinkedHashMap<>();
        Map<Long, BigDecimal> totals = new LinkedHashMap<>();
        for (Transaction t : transactions) {
            Category top = t.getCategory().getParent() != null
                    ? t.getCategory().getParent()
                    : t.getCategory();
            names.putIfAbsent(top.getId(), top.getName());
            totals.merge(top.getId(), t.getAmount(), BigDecimal::add);
        }

        BigDecimal grandTotal = totals.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);

        List<ExpenseByCategoryResponse> result = new ArrayList<>();
        for (Map.Entry<Long, BigDecimal> entry : totals.entrySet()) {
            BigDecimal percentage = entry.getValue()
                    .multiply(new BigDecimal("100"))
                    .divide(grandTotal, 2, RoundingMode.HALF_UP);
            result.add(ExpenseByCategoryResponse.builder()
                    .categoryId(entry.getKey())
                    .categoryName(names.get(entry.getKey()))
                    .totalAmount(entry.getValue())
                    .percentage(percentage)
                    .build());
        }
        result.sort(Comparator.comparing(ExpenseByCategoryResponse::getTotalAmount).reversed());
        return result;
    }

    private User getUser(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + email));
    }
}
