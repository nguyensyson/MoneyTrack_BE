package com.money.moneytrack_be.controller;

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

    @GetMapping("/users")
    public ResponseEntity<List<UserProfileResponse>> getUsers(
            @RequestParam(defaultValue = "USER") RoleName role) {
        return ResponseEntity.ok(userService.getUsersByRole(role));
    }
}
