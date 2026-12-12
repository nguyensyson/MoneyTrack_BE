package com.money.moneytrack_be.service;

import com.money.moneytrack_be.dto.response.AdminOverviewResponse;
import com.money.moneytrack_be.dto.response.AdminOverviewResponse.CategoryUsage;
import com.money.moneytrack_be.dto.response.AdminOverviewResponse.MonthlyActivity;
import com.money.moneytrack_be.dto.response.AdminOverviewResponse.TypeCount;
import com.money.moneytrack_be.dto.response.AdminStatsResponse;
import com.money.moneytrack_be.dto.response.UserProfileResponse;
import com.money.moneytrack_be.enums.DeleteFlag;
import com.money.moneytrack_be.repository.BudgetRepository;
import com.money.moneytrack_be.repository.BudgetTemplateRepository;
import com.money.moneytrack_be.repository.CategoryRepository;
import com.money.moneytrack_be.repository.TransactionRepository;
import com.money.moneytrack_be.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AdminService {

    private static final int TOP_CATEGORY_LIMIT = 5;

    private final UserRepository userRepository;
    private final TransactionRepository transactionRepository;
    private final CategoryRepository categoryRepository;
    private final BudgetRepository budgetRepository;
    private final BudgetTemplateRepository budgetTemplateRepository;

    @Transactional(readOnly = true)
    public AdminStatsResponse getStats() {
        YearMonth now = YearMonth.now();
        return AdminStatsResponse.builder()
                .totalUsers(userRepository.count())
                .totalTransactions(transactionRepository.countByDeleteFlag(DeleteFlag.ACTIVE))
                .transactionsThisMonth(transactionRepository.countByDeleteFlagAndDateBetween(
                        DeleteFlag.ACTIVE, now.atDay(1), now.atEndOfMonth()))
                .totalCategories(categoryRepository.countByParentIsNullAndDeleteFlag(DeleteFlag.ACTIVE))
                .build();
    }

    /** Activity over the last {@code months} months, the current month included. */
    @Transactional(readOnly = true)
    public AdminOverviewResponse getOverview(int months) {
        YearMonth now = YearMonth.now();
        YearMonth first = now.minusMonths(months - 1L);

        Map<YearMonth, long[]> activity = new LinkedHashMap<>(); // [transactions, activeUsers, newUsers]
        for (YearMonth m = first; !m.isAfter(now); m = m.plusMonths(1)) {
            activity.put(m, new long[3]);
        }
        for (Object[] row : transactionRepository.countMonthlyActivity(
                DeleteFlag.ACTIVE, first.atDay(1), now.atEndOfMonth())) {
            long[] cell = activity.get(YearMonth.of(toInt(row[0]), toInt(row[1])));
            if (cell != null) {
                cell[0] = ((Number) row[2]).longValue();
                cell[1] = ((Number) row[3]).longValue();
            }
        }
        for (LocalDateTime created : userRepository.findCreatedAtSince(first.atDay(1).atStartOfDay())) {
            long[] cell = activity.get(YearMonth.from(created));
            if (cell != null) cell[2]++;
        }

        List<MonthlyActivity> monthly = activity.entrySet().stream()
                .map(e -> MonthlyActivity.builder()
                        .year(e.getKey().getYear())
                        .month(e.getKey().getMonthValue())
                        .transactions(e.getValue()[0])
                        .activeUsers(e.getValue()[1])
                        .newUsers(e.getValue()[2])
                        .build())
                .toList();

        List<TypeCount> byType = transactionRepository.countByType(DeleteFlag.ACTIVE).stream()
                .map(row -> TypeCount.builder()
                        .type(String.valueOf(row[0]))
                        .count(((Number) row[1]).longValue())
                        .build())
                .sorted(Comparator.comparing(TypeCount::getType))
                .toList();

        return AdminOverviewResponse.builder()
                .newUsersThisMonth(activity.get(now)[2])
                .activeUsersThisMonth(activity.get(now)[1])
                .activeBudgets(budgetRepository.countByDeleteFlag(DeleteFlag.ACTIVE))
                .activeBudgetTemplates(budgetTemplateRepository.countByActiveTrueAndDeleteFlag(DeleteFlag.ACTIVE))
                .totalBudgetTemplates(budgetTemplateRepository.countByDeleteFlag(DeleteFlag.ACTIVE))
                .monthlyActivity(monthly)
                .transactionsByType(byType)
                .topCategories(topCategories(first, now))
                .recentUsers(userRepository.findTop5ByOrderByIdDesc().stream()
                        .map(UserProfileResponse::from)
                        .toList())
                .build();
    }

    /** Sub-category usage is counted towards its parent. */
    private List<CategoryUsage> topCategories(YearMonth first, YearMonth last) {
        Map<Long, CategoryUsage.CategoryUsageBuilder> builders = new HashMap<>();
        Map<Long, Long> counts = new HashMap<>();
        for (Object[] row : transactionRepository.countByCategory(
                DeleteFlag.ACTIVE, first.atDay(1), last.atEndOfMonth())) {
            boolean hasParent = row[3] != null;
            Long id = (Long) (hasParent ? row[3] : row[0]);
            String name = (String) (hasParent ? row[4] : row[1]);
            Object type = hasParent ? row[5] : row[2];
            builders.putIfAbsent(id, CategoryUsage.builder().categoryId(id).name(name).type(String.valueOf(type)));
            counts.merge(id, ((Number) row[6]).longValue(), Long::sum);
        }
        List<CategoryUsage> result = new ArrayList<>();
        counts.forEach((id, count) -> result.add(builders.get(id).transactions(count).build()));
        result.sort(Comparator.comparingLong(CategoryUsage::getTransactions).reversed()
                .thenComparing(CategoryUsage::getName));
        return result.subList(0, Math.min(TOP_CATEGORY_LIMIT, result.size()));
    }

    private static int toInt(Object value) {
        return ((Number) value).intValue();
    }
}
