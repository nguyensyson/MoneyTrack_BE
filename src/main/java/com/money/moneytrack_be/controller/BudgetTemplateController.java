package com.money.moneytrack_be.controller;

import com.money.moneytrack_be.dto.request.BudgetTemplateRequest;
import com.money.moneytrack_be.dto.response.BudgetTemplateResponse;
import com.money.moneytrack_be.service.BudgetTemplateService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequiredArgsConstructor
public class BudgetTemplateController {

    private final BudgetTemplateService templateService;

    /** Active templates for any signed-in user. */
    @GetMapping("/api/budget-templates")
    public ResponseEntity<List<BudgetTemplateResponse>> getActiveTemplates() {
        return ResponseEntity.ok(templateService.getActiveTemplates());
    }

    // ------------------------------------------------------------------ admin

    @GetMapping("/api/admin/budget-templates")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<BudgetTemplateResponse>> getAllTemplates() {
        return ResponseEntity.ok(templateService.getAllTemplates());
    }

    @PostMapping("/api/admin/budget-templates")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<BudgetTemplateResponse> create(@Valid @RequestBody BudgetTemplateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(templateService.create(request));
    }

    @PutMapping("/api/admin/budget-templates/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<BudgetTemplateResponse> update(@PathVariable Long id,
                                                         @Valid @RequestBody BudgetTemplateRequest request) {
        return ResponseEntity.ok(templateService.update(id, request));
    }

    /** Body: {"active": true|false} */
    @PatchMapping("/api/admin/budget-templates/{id}/active")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<BudgetTemplateResponse> setActive(@PathVariable Long id,
                                                            @RequestBody Map<String, Boolean> body) {
        return ResponseEntity.ok(templateService.setActive(id, Boolean.TRUE.equals(body.get("active"))));
    }

    @DeleteMapping("/api/admin/budget-templates/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        templateService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
