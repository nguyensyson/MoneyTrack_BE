package com.money.moneytrack_be.dto.request;

import com.money.moneytrack_be.enums.BudgetPeriod;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
public class BudgetTemplateRequest {

    @NotBlank(message = "Tên mẫu không được để trống")
    @Size(max = 100, message = "Tên mẫu tối đa 100 ký tự")
    private String name;

    @Size(max = 500, message = "Mô tả tối đa 500 ký tự")
    private String description;

    /** Defaults to true when omitted. */
    private Boolean active;

    @NotEmpty(message = "Mẫu phải có ít nhất 1 ngân sách")
    @Size(max = 20, message = "Mẫu có tối đa 20 ngân sách")
    @Valid
    private List<Item> items = new ArrayList<>();

    @Getter
    @Setter
    public static class Item {

        @NotBlank(message = "Tên ngân sách trong mẫu không được để trống")
        @Size(max = 100, message = "Tên ngân sách tối đa 100 ký tự")
        private String name;

        @NotNull(message = "Tỷ lệ % thu nhập là bắt buộc")
        @DecimalMin(value = "0.1", message = "Tỷ lệ % thu nhập phải từ 0,1 đến 100")
        @DecimalMax(value = "100", message = "Tỷ lệ % thu nhập phải từ 0,1 đến 100")
        @Digits(integer = 3, fraction = 2, message = "Tỷ lệ % không hợp lệ")
        private BigDecimal percent;

        @NotNull(message = "Chu kỳ là bắt buộc (WEEKLY hoặc MONTHLY)")
        private BudgetPeriod period;

        private List<Long> categoryIds = new ArrayList<>();
    }
}
