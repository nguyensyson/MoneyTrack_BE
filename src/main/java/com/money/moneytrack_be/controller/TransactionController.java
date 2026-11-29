package com.money.moneytrack_be.controller;

import com.money.moneytrack_be.dto.request.TransactionRequest;
import com.money.moneytrack_be.dto.response.BudgetAlertResponse;
import com.money.moneytrack_be.dto.response.TransactionResponse;
import com.money.moneytrack_be.entity.Transaction;
import com.money.moneytrack_be.service.BudgetAlertService;
import com.money.moneytrack_be.service.TransactionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.SortDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/transactions")
@RequiredArgsConstructor
public class TransactionController {

    private final TransactionService transactionService;
    private final BudgetAlertService budgetAlertService;

    @PostMapping
    public ResponseEntity<TransactionResponse> create(
            @AuthenticationPrincipal UserDetails userDetails,
            @Valid @RequestBody TransactionRequest request) {
        Transaction transaction = transactionService.create(
                userDetails.getUsername(),
                request.getAmount(),
                request.getType(),
                request.getCategoryId(),
                request.getDescription(),
                request.getDate());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(TransactionResponse.from(transaction, evaluateBudgets(userDetails, transaction)));
    }

    @GetMapping
    public ResponseEntity<Page<TransactionResponse>> getTransactions(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam(defaultValue = "current") String month,
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) Long categoryId,
            @PageableDefault(size = 20)
            @SortDefault.SortDefaults({
                    @SortDefault(sort = "date", direction = Sort.Direction.DESC),
                    @SortDefault(sort = "id", direction = Sort.Direction.DESC)
            }) Pageable pageable) {
        Page<TransactionResponse> page = transactionService
                .getTransactions(userDetails.getUsername(), month, year, categoryId, pageable)
                .map(TransactionResponse::from);
        return ResponseEntity.ok(page);
    }

    @PutMapping("/{id}")
    public ResponseEntity<TransactionResponse> update(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Long id,
            @Valid @RequestBody TransactionRequest request) {
        Transaction transaction = transactionService.update(
                userDetails.getUsername(),
                id,
                request.getAmount(),
                request.getType(),
                request.getCategoryId(),
                request.getDescription(),
                request.getDate());
        return ResponseEntity.ok(TransactionResponse.from(transaction, evaluateBudgets(userDetails, transaction)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Long id) {
        transactionService.delete(userDetails.getUsername(), id);
        return ResponseEntity.noContent().build();
    }

    /**
     * Runs after the transaction has been committed, so a failure here never loses the user's
     * transaction; at worst the alerts for this save are skipped.
     */
    private List<BudgetAlertResponse> evaluateBudgets(UserDetails userDetails, Transaction transaction) {
        try {
            return budgetAlertService.evaluate(userDetails.getUsername(), transaction.getId());
        } catch (RuntimeException ex) {
            log.warn("Budget evaluation failed for transaction {}", transaction.getId(), ex);
            return List.of();
        }
    }
}
