package com.money.moneytrack_be.controller;

import com.money.moneytrack_be.dto.response.AdminOverviewResponse;
import com.money.moneytrack_be.dto.response.AdminStatsResponse;
import com.money.moneytrack_be.dto.response.UserProfileResponse;
import com.money.moneytrack_be.enums.RoleName;
import com.money.moneytrack_be.service.AdminService;
import com.money.moneytrack_be.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final AdminService adminService;
    private final UserService userService;

    @GetMapping("/stats")
    public ResponseEntity<AdminStatsResponse> getStats() {
        return ResponseEntity.ok(adminService.getStats());
    }

    /** Activity over the last {@code months} months (1–24), the current month included. */
    @GetMapping("/overview")
    public ResponseEntity<AdminOverviewResponse> getOverview(@RequestParam(defaultValue = "6") int months) {
        return ResponseEntity.ok(adminService.getOverview(Math.max(1, Math.min(24, months))));
    }

    @GetMapping("/users")
    public ResponseEntity<List<UserProfileResponse>> getUsers(
            @RequestParam(defaultValue = "USER") RoleName role) {
        return ResponseEntity.ok(userService.getUsersByRole(role));
    }
}
