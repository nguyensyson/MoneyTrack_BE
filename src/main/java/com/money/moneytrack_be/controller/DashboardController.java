package com.money.moneytrack_be.controller;

import com.money.moneytrack_be.dto.request.UserDashboardRequest;
import com.money.moneytrack_be.dto.response.DashboardTemplateResponse;
import com.money.moneytrack_be.dto.response.UserDashboardResponse;
import com.money.moneytrack_be.dto.response.WidgetTypeResponse;
import com.money.moneytrack_be.service.DashboardTemplateService;
import com.money.moneytrack_be.service.DashboardWidgetTypeService;
import com.money.moneytrack_be.service.UserDashboardService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final UserDashboardService dashboardService;
    private final DashboardTemplateService templateService;
    private final DashboardWidgetTypeService widgetTypeService;

    @GetMapping("/me")
    public ResponseEntity<UserDashboardResponse> get(@AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(dashboardService.get(userDetails.getUsername()));
    }

    @PutMapping("/me")
    public ResponseEntity<UserDashboardResponse> save(@AuthenticationPrincipal UserDetails userDetails,
                                                      @Valid @RequestBody UserDashboardRequest request) {
        return ResponseEntity.ok(dashboardService.save(userDetails.getUsername(), request));
    }

    @DeleteMapping("/me")
    public ResponseEntity<UserDashboardResponse> reset(@AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(dashboardService.reset(userDetails.getUsername()));
    }

    @GetMapping("/widget-types")
    public ResponseEntity<List<WidgetTypeResponse>> getWidgetTypes() {
        return ResponseEntity.ok(widgetTypeService.getAll());
    }

    @GetMapping("/templates")
    public ResponseEntity<List<DashboardTemplateResponse>> getTemplates() {
        return ResponseEntity.ok(templateService.getActiveTemplates());
    }
}
