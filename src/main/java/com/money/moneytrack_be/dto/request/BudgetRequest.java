package com.money.moneytrack_be.dto.request;

import com.money.moneytrack_be.enums.BudgetPeriod;
import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
public class BudgetRequest {

    @NotBlank(message = "Tên ngân sách không được để trống")
    @Size(max = 100, message = "Tên ngân sách tối đa 100 ký tự")
    private String name;

    @NotNull(message = "Số tiền ngân sách là bắt buộc")
    @DecimalMin(value = "1", message = "Số tiền ngân sách phải lớn hơn 0")
    @Digits(integer = 13, fraction = 2, message = "Số tiền ngân sách không hợp lệ")
    private BigDecimal amount;

    @NotNull(message = "Chu kỳ ngân sách là bắt buộc (WEEKLY hoặc MONTHLY)")
    private BudgetPeriod period;

    /** Defaults to 80 when omitted. */
    @Min(value = 50, message = "Ngưỡng cảnh báo phải từ 50% đến 99%")
    @Max(value = 99, message = "Ngưỡng cảnh báo phải từ 50% đến 99%")
    private Integer warningThreshold;

    /** Empty list = total budget covering every expense. */
    private List<Long> categoryIds = new ArrayList<>();
}
