package com.money.moneytrack_be.service;

import com.money.moneytrack_be.dto.response.AdminStatsResponse;
import com.money.moneytrack_be.enums.DeleteFlag;
import com.money.moneytrack_be.repository.CategoryRepository;
import com.money.moneytrack_be.repository.TransactionRepository;
import com.money.moneytrack_be.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.YearMonth;

@Service
@RequiredArgsConstructor
public class AdminService {

    private final UserRepository userRepository;
    private final TransactionRepository transactionRepository;
    private final CategoryRepository categoryRepository;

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
}
