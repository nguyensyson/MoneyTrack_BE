package com.money.moneytrack_be.controller;

import com.money.moneytrack_be.dto.response.DailyExpenseResponse;
import com.money.moneytrack_be.dto.response.ExpenseByCategoryResponse;
import com.money.moneytrack_be.dto.response.MonthlyTrendResponse;
import com.money.moneytrack_be.dto.response.SummaryResponse;
import com.money.moneytrack_be.service.StatisticsService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/statistics")
@RequiredArgsConstructor
public class StatisticsController {

    private final StatisticsService statisticsService;

    @GetMapping("/summary")
    public ResponseEntity<SummaryResponse> getSummary(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam(defaultValue = "current") String month,
            @RequestParam(required = false) Integer year) {
        return ResponseEntity.ok(statisticsService.getSummary(userDetails.getUsername(), month, year));
    }

    @GetMapping("/expense-by-category")
    public ResponseEntity<List<ExpenseByCategoryResponse>> getExpenseByCategory(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam(defaultValue = "current") String month,
            @RequestParam(required = false) Integer year) {
        return ResponseEntity.ok(statisticsService.getExpenseByCategory(userDetails.getUsername(), month, year));
    }

    @GetMapping("/income-by-category")
    public ResponseEntity<List<ExpenseByCategoryResponse>> getIncomeByCategory(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam(defaultValue = "current") String month,
            @RequestParam(required = false) Integer year) {
        return ResponseEntity.ok(statisticsService.getIncomeByCategory(userDetails.getUsername(), month, year));
    }

    @GetMapping("/trend")
    public ResponseEntity<List<MonthlyTrendResponse>> getTrend(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam(defaultValue = "current") String month,
            @RequestParam(required = false) Integer year,
            @RequestParam(defaultValue = "6") int months) {
        return ResponseEntity.ok(statisticsService.getTrend(userDetails.getUsername(), month, year, months));
    }

    @GetMapping("/daily-expense")
    public ResponseEntity<List<DailyExpenseResponse>> getDailyExpense(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam(defaultValue = "current") String month,
            @RequestParam(required = false) Integer year) {
        return ResponseEntity.ok(statisticsService.getDailyExpense(userDetails.getUsername(), month, year));
    }
}
