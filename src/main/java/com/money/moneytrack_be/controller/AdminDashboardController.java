package com.money.moneytrack_be.controller;

import com.money.moneytrack_be.dto.request.DashboardTemplateRequest;
import com.money.moneytrack_be.dto.request.WidgetTypeRequest;
import com.money.moneytrack_be.dto.response.DashboardTemplateResponse;
import com.money.moneytrack_be.dto.response.WidgetTypeResponse;
import com.money.moneytrack_be.service.DashboardTemplateService;
import com.money.moneytrack_be.service.DashboardWidgetTypeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminDashboardController {

    private final DashboardTemplateService templateService;
    private final DashboardWidgetTypeService widgetTypeService;

    @GetMapping("/dashboard-templates")
    public ResponseEntity<List<DashboardTemplateResponse>> getTemplates() {
        return ResponseEntity.ok(templateService.getAllTemplates());
    }

    @PostMapping("/dashboard-templates")
    public ResponseEntity<DashboardTemplateResponse> create(@Valid @RequestBody DashboardTemplateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(templateService.create(request));
    }

    @PutMapping("/dashboard-templates/{id}")
    public ResponseEntity<DashboardTemplateResponse> update(@PathVariable Long id,
                                                            @Valid @RequestBody DashboardTemplateRequest request) {
        return ResponseEntity.ok(templateService.update(id, request));
    }

    /** Body: {"active": true|false} */
    @PatchMapping("/dashboard-templates/{id}/active")
    public ResponseEntity<DashboardTemplateResponse> setActive(@PathVariable Long id,
                                                               @RequestBody Map<String, Boolean> body) {
        return ResponseEntity.ok(templateService.setActive(id, Boolean.TRUE.equals(body.get("active"))));
    }

    @PutMapping("/dashboard-templates/{id}/default")
    public ResponseEntity<DashboardTemplateResponse> setDefault(@PathVariable Long id) {
        return ResponseEntity.ok(templateService.setDefault(id));
    }

    @DeleteMapping("/dashboard-templates/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        templateService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/widget-types")
    public ResponseEntity<List<WidgetTypeResponse>> getWidgetTypes() {
        return ResponseEntity.ok(widgetTypeService.getAll());
    }

    @PutMapping("/widget-types/{code}")
    public ResponseEntity<WidgetTypeResponse> updateWidgetType(@PathVariable String code,
                                                               @Valid @RequestBody WidgetTypeRequest request) {
        return ResponseEntity.ok(widgetTypeService.update(code, request));
    }
}
