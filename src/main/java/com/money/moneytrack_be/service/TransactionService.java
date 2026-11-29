package com.money.moneytrack_be.service;

import com.money.moneytrack_be.entity.Category;
import com.money.moneytrack_be.entity.Transaction;
import com.money.moneytrack_be.entity.User;
import com.money.moneytrack_be.enums.DeleteFlag;
import com.money.moneytrack_be.enums.TransactionType;
import com.money.moneytrack_be.exception.BadRequestException;
import com.money.moneytrack_be.exception.ResourceNotFoundException;
import com.money.moneytrack_be.repository.CategoryRepository;
import com.money.moneytrack_be.repository.TransactionRepository;
import com.money.moneytrack_be.repository.UserRepository;
import com.money.moneytrack_be.util.PeriodResolver;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;

@Service
@RequiredArgsConstructor
public class TransactionService {

    private final TransactionRepository transactionRepository;
    private final CategoryRepository categoryRepository;
    private final UserRepository userRepository;

    @Transactional
    public Transaction create(String userEmail, BigDecimal amount, TransactionType type,
                              Long categoryId, String description, LocalDate date) {
        validateAmount(amount);

        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userEmail));

        Transaction transaction = Transaction.builder()
                .amount(amount)
                .type(type)
                .category(resolveCategory(categoryId, type))
                .description(description)
                .date(date)
                .user(user)
                .deleteFlag(DeleteFlag.ACTIVE)
                .build();

        return transactionRepository.save(transaction);
    }

    @Transactional(readOnly = true)
    public Page<Transaction> getTransactions(String userEmail, String month, Integer year,
                                             Long categoryId, Pageable pageable) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userEmail));

        YearMonth yearMonth = PeriodResolver.resolve(month, year);

        return transactionRepository.findByUserAndDeleteFlagAndDateRangeAndOptionalCategory(
                user, DeleteFlag.ACTIVE, yearMonth.atDay(1), yearMonth.atEndOfMonth(), categoryId, pageable);
    }

    @Transactional
    public Transaction update(String userEmail, Long transactionId, BigDecimal amount,
                              TransactionType type, Long categoryId, String description, LocalDate date) {
        Transaction transaction = getOwnedTransaction(userEmail, transactionId);
        validateAmount(amount);

        transaction.setAmount(amount);
        transaction.setType(type);
        transaction.setCategory(resolveCategory(categoryId, type));
        transaction.setDescription(description);
        transaction.setDate(date);

        return transactionRepository.save(transaction);
    }

    @Transactional
    public void delete(String userEmail, Long transactionId) {
        Transaction transaction = getOwnedTransaction(userEmail, transactionId);
        transaction.setDeleteFlag(DeleteFlag.DELETED);
        transactionRepository.save(transaction);
    }

    private void validateAmount(BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BadRequestException("Amount must be greater than 0");
        }
    }

    private Category resolveCategory(Long categoryId, TransactionType type) {
        Category category = categoryRepository.findById(categoryId)
                .filter(c -> c.getDeleteFlag() == DeleteFlag.ACTIVE)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found with id: " + categoryId));

        if (!category.getType().name().equals(type.name())) {
            throw new BadRequestException(
                    "Category type " + category.getType() + " does not match transaction type " + type);
        }
        return category;
    }

    /** Returns an active transaction owned by the user; deleted transactions are treated as not found. */
    private Transaction getOwnedTransaction(String userEmail, Long transactionId) {
        Transaction transaction = transactionRepository.findById(transactionId)
                .filter(t -> t.getDeleteFlag() == DeleteFlag.ACTIVE)
                .orElseThrow(() -> new ResourceNotFoundException("Transaction not found with id: " + transactionId));

        if (!transaction.getUser().getEmail().equals(userEmail)) {
            throw new AccessDeniedException("You do not have permission to modify this transaction");
        }

        return transaction;
    }
}
