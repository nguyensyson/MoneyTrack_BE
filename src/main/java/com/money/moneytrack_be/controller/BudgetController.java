package com.money.moneytrack_be.controller;

import com.money.moneytrack_be.dto.request.BudgetRequest;
import com.money.moneytrack_be.dto.request.BulkBudgetRequest;
import com.money.moneytrack_be.dto.response.BudgetResponse;
import com.money.moneytrack_be.dto.response.BudgetSuggestionResponse;
import com.money.moneytrack_be.service.BudgetService;
import com.money.moneytrack_be.service.BudgetSuggestionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/budgets")
@RequiredArgsConstructor
public class BudgetController {

    private final BudgetService budgetService;
    private final BudgetSuggestionService budgetSuggestionService;

    /** Budgets with progress for the period containing {@code date} (default: today). */
    @GetMapping
    public ResponseEntity<List<BudgetResponse>> getBudgets(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ResponseEntity.ok(budgetService.getBudgets(userDetails.getUsername(), date));
    }

    @GetMapping("/{id}")
    public ResponseEntity<BudgetResponse> getBudget(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Long id,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ResponseEntity.ok(budgetService.getBudget(userDetails.getUsername(), id, date));
    }

    @PostMapping
    public ResponseEntity<BudgetResponse> create(
            @AuthenticationPrincipal UserDetails userDetails,
            @Valid @RequestBody BudgetRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(budgetService.create(userDetails.getUsername(), request));
    }

    /** Creates several budgets at once (applying a template). Duplicate names are skipped. */
    @PostMapping("/bulk")
    public ResponseEntity<BudgetService.BulkBudgetResponse> createAll(
            @AuthenticationPrincipal UserDetails userDetails,
            @Valid @RequestBody BulkBudgetRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(budgetService.createAll(userDetails.getUsername(), request.getBudgets()));
    }

    /** Spending habits, average income and tips based on the last 3 complete months. */
    @GetMapping("/suggestions")
    public ResponseEntity<BudgetSuggestionResponse> getSuggestions(@AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(budgetSuggestionService.getSuggestions(userDetails.getUsername()));
    }

    @PutMapping("/{id}")
    public ResponseEntity<BudgetResponse> update(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Long id,
            @Valid @RequestBody BudgetRequest request) {
        return ResponseEntity.ok(budgetService.update(userDetails.getUsername(), id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Long id) {
        budgetService.delete(userDetails.getUsername(), id);
        return ResponseEntity.noContent().build();
    }
}
