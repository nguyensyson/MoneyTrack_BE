package com.money.moneytrack_be.service;

import com.money.moneytrack_be.entity.Transaction;
import com.money.moneytrack_be.entity.User;
import com.money.moneytrack_be.enums.DeleteFlag;
import com.money.moneytrack_be.enums.TransactionType;
import com.money.moneytrack_be.exception.ResourceNotFoundException;
import com.money.moneytrack_be.repository.CategoryRepository;
import com.money.moneytrack_be.repository.TransactionRepository;
import com.money.moneytrack_be.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TransactionServiceTest {

    @Mock
    TransactionRepository transactionRepository;
    @Mock
    CategoryRepository categoryRepository;
    @Mock
    UserRepository userRepository;

    @InjectMocks
    TransactionService service;

    private Transaction transaction(String ownerEmail, DeleteFlag flag) {
        User owner = User.builder().id(1L).email(ownerEmail).build();
        return Transaction.builder().id(10L).user(owner).deleteFlag(flag).build();
    }

    @Test
    void deletingAlreadyDeletedTransactionIsNotFound() {
        when(transactionRepository.findById(10L))
                .thenReturn(Optional.of(transaction("a@x.com", DeleteFlag.DELETED)));

        assertThatThrownBy(() -> service.delete("a@x.com", 10L))
                .isInstanceOf(ResourceNotFoundException.class);
        verify(transactionRepository, never()).save(any());
    }

    @Test
    void updatingDeletedTransactionIsNotFound() {
        when(transactionRepository.findById(10L))
                .thenReturn(Optional.of(transaction("a@x.com", DeleteFlag.DELETED)));

        assertThatThrownBy(() -> service.update("a@x.com", 10L, BigDecimal.TEN,
                TransactionType.EXPENSE, 1L, null, LocalDate.now()))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void cannotDeleteAnotherUsersTransaction() {
        when(transactionRepository.findById(10L))
                .thenReturn(Optional.of(transaction("owner@x.com", DeleteFlag.ACTIVE)));

        assertThatThrownBy(() -> service.delete("intruder@x.com", 10L))
                .isInstanceOf(AccessDeniedException.class);
    }
}
