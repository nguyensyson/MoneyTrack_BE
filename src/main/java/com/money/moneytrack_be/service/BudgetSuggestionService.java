package com.money.moneytrack_be.service;

import com.money.moneytrack_be.dto.response.BudgetSuggestionResponse;
import com.money.moneytrack_be.dto.response.BudgetSuggestionResponse.Habit;
import com.money.moneytrack_be.dto.response.BudgetSuggestionResponse.Tip;
import com.money.moneytrack_be.entity.Budget;
import com.money.moneytrack_be.entity.Category;
import com.money.moneytrack_be.entity.Transaction;
import com.money.moneytrack_be.entity.User;
import com.money.moneytrack_be.enums.BudgetPeriod;
import com.money.moneytrack_be.enums.DeleteFlag;
import com.money.moneytrack_be.enums.TransactionType;
import com.money.moneytrack_be.exception.ResourceNotFoundException;
import com.money.moneytrack_be.repository.BudgetRepository;
import com.money.moneytrack_be.repository.TransactionRepository;
import com.money.moneytrack_be.repository.UserRepository;
import com.money.moneytrack_be.util.BudgetPeriodResolver;
import com.money.moneytrack_be.util.MoneyFormat;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.*;

/**
 * Rule-based budget suggestions from the user's own history: average income/expense of the last 3
 * complete months, per-category spending habits and short tips.
 */
@Service
@RequiredArgsConstructor
public class BudgetSuggestionService {

    static final int MONTHS = 3;
    private static final int MAX_HABITS = 6;
    private static final BigDecimal HABIT_FACTOR = new BigDecimal("0.9");
    private static final BigDecimal ROUND_TO = new BigDecimal("10000");
    private static final BigDecimal HUNDRED = new BigDecimal("100");

    private final TransactionRepository transactionRepository;
    private final BudgetRepository budgetRepository;
    private final UserRepository userRepository;
    private final BudgetService budgetService;

    @Transactional(readOnly = true)
    public BudgetSuggestionResponse getSuggestions(String userEmail) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userEmail));
        LocalDate today = LocalDate.now();
        YearMonth current = YearMonth.from(today);
        LocalDate start = current.minusMonths(MONTHS).atDay(1);
        LocalDate end = current.minusMonths(1).atEndOfMonth();

        List<Transaction> expenses = transactionRepository.findByUserAndTypeAndDeleteFlagAndDateRange(
                user, TransactionType.EXPENSE, DeleteFlag.ACTIVE, start, end);
        List<Transaction> incomes = transactionRepository.findByUserAndTypeAndDeleteFlagAndDateRange(
                user, TransactionType.INCOME, DeleteFlag.ACTIVE, start, end);

        boolean usingCurrentMonth = false;
        if (expenses.isEmpty() && incomes.isEmpty()) {
            // New user: fall back to the current month so far
            usingCurrentMonth = true;
            expenses = transactionRepository.findByUserAndTypeAndDeleteFlagAndDateRange(
                    user, TransactionType.EXPENSE, DeleteFlag.ACTIVE, current.atDay(1), today);
            incomes = transactionRepository.findByUserAndTypeAndDeleteFlagAndDateRange(
                    user, TransactionType.INCOME, DeleteFlag.ACTIVE, current.atDay(1), today);
        }

        Set<YearMonth> months = new HashSet<>();
        expenses.forEach(t -> months.add(YearMonth.from(t.getDate())));
        incomes.forEach(t -> months.add(YearMonth.from(t.getDate())));
        int monthsAnalysed = months.size();

        BigDecimal avgIncome = average(sum(incomes), monthsAnalysed);
        BigDecimal avgExpense = average(sum(expenses), monthsAnalysed);

        List<Budget> budgets = budgetRepository.findByUserAndDeleteFlagOrderByIdAsc(user, DeleteFlag.ACTIVE);
        List<Habit> habits = buildHabits(expenses, monthsAnalysed, budgets);

        return BudgetSuggestionResponse.builder()
                .averageMonthlyIncome(avgIncome)
                .averageMonthlyExpense(avgExpense)
                .monthsAnalysed(monthsAnalysed)
                .habits(habits)
                .tips(buildTips(usingCurrentMonth, monthsAnalysed, avgIncome, avgExpense, habits, budgets, today))
                .build();
    }

    private List<Habit> buildHabits(List<Transaction> expenses, int months, List<Budget> budgets) {
        if (months == 0) {
            return List.of();
        }
        Map<Long, Category> tops = new LinkedHashMap<>();
        Map<Long, BigDecimal> totals = new HashMap<>();
        for (Transaction t : expenses) {
            Category top = t.getCategory().getParent() != null ? t.getCategory().getParent() : t.getCategory();
            tops.putIfAbsent(top.getId(), top);
            totals.merge(top.getId(), t.getAmount(), BigDecimal::add);
        }

        // Only a budget on the top-level category itself counts; a budget on one child (e.g. "Thuê nhà")
        // does not cover the rest of the parent (electricity, water...).
        Set<Long> budgeted = new HashSet<>();
        for (Budget b : budgets) {
            for (Category c : b.getCategories()) {
                budgeted.add(c.getId());
            }
        }

        return totals.entrySet().stream()
                .sorted(Map.Entry.<Long, BigDecimal>comparingByValue().reversed())
                .limit(MAX_HABITS)
                .map(e -> {
                    BigDecimal avg = average(e.getValue(), months);
                    return Habit.builder()
                            .categoryId(e.getKey())
                            .categoryName(tops.get(e.getKey()).getName())
                            .averageSpent(avg)
                            .suggestedAmount(suggest(avg))
                            .coveredByBudget(budgeted.contains(e.getKey()))
                            .build();
                })
                .toList();
    }

    private List<Tip> buildTips(boolean usingCurrentMonth, int months, BigDecimal avgIncome, BigDecimal avgExpense,
                                List<Habit> habits, List<Budget> budgets, LocalDate today) {
        List<Tip> tips = new ArrayList<>();

        if (months == 0) {
            tips.add(info("Chưa có dữ liệu giao dịch. Hãy ghi chép thu chi khoảng 1 tháng để nhận gợi ý chính xác hơn, "
                    + "hoặc bắt đầu ngay với một mẫu ngân sách."));
        } else if (usingCurrentMonth) {
            tips.add(info("Gợi ý đang dựa trên dữ liệu của tháng này. Số liệu sẽ chính xác hơn sau khi bạn có đủ 1 tháng trọn vẹn."));
        }

        if (avgIncome.signum() > 0) {
            if (avgExpense.compareTo(avgIncome) > 0) {
                tips.add(warning("Chi tiêu trung bình (" + MoneyFormat.vnd(avgExpense) + "/tháng) đang vượt thu nhập ("
                        + MoneyFormat.vnd(avgIncome) + "/tháng). Hãy đặt ngân sách cho các khoản chi lớn nhất."));
            } else {
                BigDecimal saving = avgIncome.subtract(avgExpense).multiply(HUNDRED)
                        .divide(avgIncome, 0, RoundingMode.HALF_UP);
                if (saving.compareTo(new BigDecimal("20")) < 0) {
                    tips.add(warning("Bạn đang tiết kiệm khoảng " + saving + "% thu nhập. Quy tắc 50/30/20 khuyến nghị "
                            + "để dành ít nhất 20%."));
                } else {
                    tips.add(info("Tốt lắm! Bạn đang tiết kiệm khoảng " + saving + "% thu nhập mỗi tháng."));
                }
            }
        }

        if (!habits.isEmpty() && avgExpense.signum() > 0) {
            Habit top = habits.get(0);
            BigDecimal share = top.getAverageSpent().multiply(HUNDRED).divide(avgExpense, 0, RoundingMode.HALF_UP);
            if (share.compareTo(new BigDecimal("40")) >= 0) {
                tips.add(info(top.getCategoryName() + " chiếm khoảng " + share + "% tổng chi tiêu của bạn"
                        + (top.isCoveredByBudget() ? "." : ". Đây là khoản nên đặt ngân sách đầu tiên.")));
            }
        }

        // Budgets exceeded in the previous period
        for (Budget b : budgets) {
            LocalDate previous = b.getPeriod() == BudgetPeriod.WEEKLY ? today.minusWeeks(1) : today.minusMonths(1);
            LocalDate[] range = BudgetPeriodResolver.range(b.getPeriod(), previous);
            BigDecimal spent = budgetService.computeSpent(b, range);
            if (spent.compareTo(b.getAmount()) > 0) {
                String when = b.getPeriod() == BudgetPeriod.WEEKLY ? "Tuần trước" : "Tháng trước";
                tips.add(warning(when + " bạn đã vượt ngân sách \"" + b.getName() + "\" ("
                        + MoneyFormat.vnd(spent) + "/" + MoneyFormat.vnd(b.getAmount())
                        + "). Cân nhắc tăng hạn mức hoặc hạ ngưỡng cảnh báo để được nhắc sớm hơn."));
            }
        }

        if (budgets.isEmpty()) {
            tips.add(info("Bạn chưa có ngân sách nào. Thử \"Dùng mẫu\" để tạo nhanh bộ ngân sách theo thu nhập."));
        }
        return tips;
    }

    static BigDecimal suggest(BigDecimal average) {
        BigDecimal value = average.multiply(HABIT_FACTOR)
                .divide(ROUND_TO, 0, RoundingMode.HALF_UP)
                .multiply(ROUND_TO);
        return value.max(ROUND_TO);
    }

    private static BigDecimal sum(List<Transaction> list) {
        return list.stream().map(Transaction::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static BigDecimal average(BigDecimal total, int months) {
        return months == 0 ? BigDecimal.ZERO : total.divide(BigDecimal.valueOf(months), 0, RoundingMode.HALF_UP);
    }

    private static Tip info(String message) {
        return Tip.builder().level("INFO").message(message).build();
    }

    private static Tip warning(String message) {
        return Tip.builder().level("WARNING").message(message).build();
    }
}
