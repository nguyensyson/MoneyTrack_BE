package com.money.moneytrack_be.service;

import com.money.moneytrack_be.dto.request.BudgetRequest;
import com.money.moneytrack_be.dto.response.BudgetResponse;
import com.money.moneytrack_be.entity.Budget;
import com.money.moneytrack_be.entity.Category;
import com.money.moneytrack_be.entity.User;
import com.money.moneytrack_be.enums.BudgetStatus;
import com.money.moneytrack_be.enums.CategoryType;
import com.money.moneytrack_be.enums.DeleteFlag;
import com.money.moneytrack_be.enums.TransactionType;
import com.money.moneytrack_be.exception.BadRequestException;
import com.money.moneytrack_be.exception.ResourceNotFoundException;
import com.money.moneytrack_be.repository.BudgetRepository;
import com.money.moneytrack_be.repository.CategoryRepository;
import com.money.moneytrack_be.repository.TransactionRepository;
import com.money.moneytrack_be.repository.UserRepository;
import com.money.moneytrack_be.util.BudgetPeriodResolver;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class BudgetService {

    private static final BigDecimal HUNDRED = new BigDecimal("100");

    private final BudgetRepository budgetRepository;
    private final CategoryRepository categoryRepository;
    private final TransactionRepository transactionRepository;
    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public List<BudgetResponse> getBudgets(String userEmail, LocalDate date) {
        User user = getUser(userEmail);
        LocalDate ref = date != null ? date : LocalDate.now();
        return budgetRepository.findByUserAndDeleteFlagOrderByIdAsc(user, DeleteFlag.ACTIVE).stream()
                .map(b -> toResponse(b, ref))
                .toList();
    }

    @Transactional(readOnly = true)
    public BudgetResponse getBudget(String userEmail, Long id, LocalDate date) {
        Budget budget = getOwnedBudget(getUser(userEmail), id);
        return toResponse(budget, date != null ? date : LocalDate.now());
    }

    @Transactional
    public BudgetResponse create(String userEmail, BudgetRequest request) {
        User user = getUser(userEmail);
        String name = request.getName().trim();
        if (budgetRepository.existsByUserAndNameIgnoreCaseAndDeleteFlag(user, name, DeleteFlag.ACTIVE)) {
            throw new BadRequestException("Bạn đã có ngân sách tên \"" + name + "\"");
        }

        Budget budget = Budget.builder()
                .user(user)
                .name(name)
                .amount(request.getAmount())
                .period(request.getPeriod())
                .warningThreshold(thresholdOrDefault(request.getWarningThreshold()))
                .categories(resolveCategories(request.getCategoryIds()))
                .build();

        return toResponse(budgetRepository.save(budget), LocalDate.now());
    }

    @Transactional
    public BudgetResponse update(String userEmail, Long id, BudgetRequest request) {
        User user = getUser(userEmail);
        Budget budget = getOwnedBudget(user, id);
        String name = request.getName().trim();
        if (budgetRepository.existsByUserAndNameIgnoreCaseAndDeleteFlagAndIdNot(user, name, DeleteFlag.ACTIVE, id)) {
            throw new BadRequestException("Bạn đã có ngân sách tên \"" + name + "\"");
        }

        budget.setName(name);
        budget.setAmount(request.getAmount());
        budget.setPeriod(request.getPeriod());
        budget.setWarningThreshold(thresholdOrDefault(request.getWarningThreshold()));
        budget.getCategories().clear();
        budget.getCategories().addAll(resolveCategories(request.getCategoryIds()));

        return toResponse(budgetRepository.save(budget), LocalDate.now());
    }

    /**
     * Creates several budgets at once (used when applying a template). Budgets whose name already exists
     * (or repeats inside the batch) are skipped; any other validation error rejects the whole batch.
     */
    @Transactional
    public BulkBudgetResponse createAll(String userEmail, List<BudgetRequest> requests) {
        User user = getUser(userEmail);
        LocalDate today = LocalDate.now();
        Set<String> seen = new HashSet<>();
        List<BudgetResponse> created = new ArrayList<>();
        List<String> skipped = new ArrayList<>();

        for (BudgetRequest request : requests) {
            String name = request.getName().trim();
            String key = name.toLowerCase(java.util.Locale.ROOT);
            if (!seen.add(key)
                    || budgetRepository.existsByUserAndNameIgnoreCaseAndDeleteFlag(user, name, DeleteFlag.ACTIVE)) {
                skipped.add(name);
                continue;
            }
            Budget budget = Budget.builder()
                    .user(user)
                    .name(name)
                    .amount(request.getAmount())
                    .period(request.getPeriod())
                    .warningThreshold(thresholdOrDefault(request.getWarningThreshold()))
                    .categories(resolveCategories(request.getCategoryIds()))
                    .build();
            created.add(toResponse(budgetRepository.save(budget), today));
        }
        return new BulkBudgetResponse(created, skipped);
    }

    public record BulkBudgetResponse(List<BudgetResponse> created, List<String> skipped) {
    }

    @Transactional
    public void delete(String userEmail, Long id) {
        Budget budget = getOwnedBudget(getUser(userEmail), id);
        budget.setDeleteFlag(DeleteFlag.DELETED);
        budgetRepository.save(budget);
    }

    // ---------------------------------------------------------------- calculation helpers

    /** Total expense covered by the budget within {@code range}. */
    public BigDecimal computeSpent(Budget budget, LocalDate[] range) {
        BigDecimal spent;
        if (budget.isTotal()) {
            spent = transactionRepository.sumByUserAndTypeAndDeleteFlagAndDateRange(
                    budget.getUser(), TransactionType.EXPENSE, DeleteFlag.ACTIVE, range[0], range[1]);
        } else {
            Set<Long> ids = activeCategoryIds(budget);
            if (ids.isEmpty()) {
                return BigDecimal.ZERO; // every category of this budget was removed by an admin
            }
            spent = transactionRepository.sumByUserAndTypeAndCategoriesAndDateRange(
                    budget.getUser(), TransactionType.EXPENSE, DeleteFlag.ACTIVE, ids, range[0], range[1]);
        }
        return spent != null ? spent : BigDecimal.ZERO;
    }

    /** True when an expense in {@code category} counts towards the budget. */
    public boolean covers(Budget budget, Category category) {
        if (budget.isTotal()) {
            return true;
        }
        Set<Long> ids = activeCategoryIds(budget);
        return ids.contains(category.getId())
                || (category.getParent() != null && ids.contains(category.getParent().getId()));
    }

    public static BigDecimal percentOf(BigDecimal spent, BigDecimal amount) {
        if (amount == null || amount.signum() <= 0) {
            return BigDecimal.ZERO;
        }
        return spent.multiply(HUNDRED).divide(amount, 2, RoundingMode.HALF_UP);
    }

    public static BudgetStatus statusOf(BigDecimal percent, int warningThreshold) {
        if (percent.compareTo(HUNDRED) >= 0) {
            return BudgetStatus.EXCEEDED;
        }
        if (percent.compareTo(BigDecimal.valueOf(warningThreshold)) >= 0) {
            return BudgetStatus.WARNING;
        }
        return BudgetStatus.OK;
    }

    BudgetResponse toResponse(Budget budget, LocalDate ref) {
        LocalDate[] range = BudgetPeriodResolver.range(budget.getPeriod(), ref);
        BigDecimal spent = computeSpent(budget, range);
        BigDecimal remaining = budget.getAmount().subtract(spent);
        BigDecimal percent = percentOf(spent, budget.getAmount());

        LocalDate today = LocalDate.now();
        long daysLeft;
        if (today.isAfter(range[1])) {
            daysLeft = 0;
        } else if (today.isBefore(range[0])) {
            daysLeft = ChronoUnit.DAYS.between(range[0], range[1]) + 1;
        } else {
            daysLeft = ChronoUnit.DAYS.between(today, range[1]) + 1;
        }
        BigDecimal dailyAllowance = daysLeft > 0 && remaining.signum() > 0
                ? remaining.divide(BigDecimal.valueOf(daysLeft), 0, RoundingMode.DOWN)
                : BigDecimal.ZERO;

        List<BudgetResponse.CategoryRef> categories = budget.getCategories().stream()
                .sorted(Comparator.comparing(Category::getId))
                .map(c -> BudgetResponse.CategoryRef.builder()
                        .id(c.getId())
                        .name(c.getName())
                        .parentId(c.getParent() != null ? c.getParent().getId() : null)
                        .active(c.getDeleteFlag() == DeleteFlag.ACTIVE)
                        .build())
                .toList();

        return BudgetResponse.builder()
                .id(budget.getId())
                .name(budget.getName())
                .amount(budget.getAmount())
                .period(budget.getPeriod())
                .warningThreshold(budget.getWarningThreshold())
                .total(budget.isTotal())
                .categories(categories)
                .periodStart(range[0])
                .periodEnd(range[1])
                .spent(spent)
                .remaining(remaining)
                .percent(percent)
                .status(statusOf(percent, budget.getWarningThreshold()))
                .daysLeft(daysLeft)
                .dailyAllowance(dailyAllowance)
                .build();
    }

    // ---------------------------------------------------------------- private helpers

    private Set<Long> activeCategoryIds(Budget budget) {
        Set<Long> ids = new HashSet<>();
        for (Category c : budget.getCategories()) {
            if (c.getDeleteFlag() == DeleteFlag.ACTIVE) {
                ids.add(c.getId());
            }
        }
        return ids;
    }

    /** Validates that every id is an active EXPENSE category. Shared with {@link BudgetTemplateService}. */
    Set<Category> resolveCategories(List<Long> categoryIds) {
        if (categoryIds == null || categoryIds.isEmpty()) {
            return new HashSet<>();
        }
        Set<Long> distinct = new LinkedHashSet<>(categoryIds);
        if (distinct.contains(null)) {
            throw new BadRequestException("Danh mục không hợp lệ");
        }
        List<Category> found = categoryRepository.findAllById(distinct);
        if (found.size() != distinct.size()) {
            throw new ResourceNotFoundException("Một hoặc nhiều danh mục không tồn tại");
        }
        for (Category c : found) {
            if (c.getDeleteFlag() != DeleteFlag.ACTIVE) {
                throw new BadRequestException("Danh mục \"" + c.getName() + "\" đã bị xoá");
            }
            if (c.getType() != CategoryType.EXPENSE) {
                throw new BadRequestException("Ngân sách chỉ áp dụng cho danh mục chi tiêu: \"" + c.getName() + "\"");
            }
        }
        return new HashSet<>(found);
    }

    private int thresholdOrDefault(Integer threshold) {
        return threshold != null ? threshold : Budget.DEFAULT_WARNING_THRESHOLD;
    }

    private Budget getOwnedBudget(User user, Long id) {
        return budgetRepository.findByIdAndUserAndDeleteFlag(id, user, DeleteFlag.ACTIVE)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy ngân sách với id: " + id));
    }

    private User getUser(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + email));
    }
}
