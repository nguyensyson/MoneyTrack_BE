package com.money.moneytrack_be.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
public class BulkBudgetRequest {

    @NotEmpty(message = "Danh sách ngân sách không được để trống")
    @Size(max = 30, message = "Tối đa 30 ngân sách mỗi lần")
    @Valid
    private List<BudgetRequest> budgets = new ArrayList<>();
}
