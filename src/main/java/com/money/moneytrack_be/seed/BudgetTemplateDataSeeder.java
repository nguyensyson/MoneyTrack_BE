package com.money.moneytrack_be.seed;

import com.money.moneytrack_be.entity.BudgetTemplate;
import com.money.moneytrack_be.entity.BudgetTemplateItem;
import com.money.moneytrack_be.entity.Category;
import com.money.moneytrack_be.enums.BudgetPeriod;
import com.money.moneytrack_be.enums.CategoryType;
import com.money.moneytrack_be.enums.DeleteFlag;
import com.money.moneytrack_be.repository.BudgetTemplateRepository;
import com.money.moneytrack_be.repository.CategoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;

/**
 * Seeds a few starter budget templates the first time the application runs (after categories exist).
 * Categories are matched by name; names that do not exist are skipped. Admins can edit everything later.
 */
@Component
@Order(20)
@RequiredArgsConstructor
public class BudgetTemplateDataSeeder implements ApplicationRunner {

    private final BudgetTemplateRepository templateRepository;
    private final CategoryRepository categoryRepository;

    private Map<String, Category> categoriesByName;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (templateRepository.count() > 0) {
            return;
        }
        categoriesByName = new HashMap<>();
        for (Category c : categoryRepository.findByTypeAndDeleteFlag(CategoryType.EXPENSE, DeleteFlag.ACTIVE)) {
            categoriesByName.putIfAbsent(c.getName(), c);
        }

        List<String> bills = List.of("Hoá đơn nước", "Hoá đơn điện", "Hoá đơn điện thoại", "Hoá đơn gas",
                "Hoá đơn internet", "Hoá đn internet", "Hoá đơn TV", "Hoá đơn tiện ích khác");

        save("Quy tắc 50/30/20",
                "50% cho nhu cầu thiết yếu, 30% cho mong muốn cá nhân, 20% còn lại để tiết kiệm/đầu tư "
                        + "(không tạo ngân sách cho phần tiết kiệm).",
                item("Nhu cầu thiết yếu", "50", BudgetPeriod.MONTHLY,
                        "Hoá đơn & Tiện ích", "Ăn uống", "Di chuyển", "Sức khoẻ", "Gia đình", "Giáo dục", "Bảo hểm"),
                item("Mong muốn cá nhân", "30", BudgetPeriod.MONTHLY,
                        "Mua sắm", "Giãi trí", "Quà tặng & Quyên góp", "Các chi phí khác"));

        save("Sinh viên",
                "Ưu tiên ăn uống và tiền trọ, theo dõi ăn uống theo tuần để không hụt tiền cuối tháng.",
                item("Tiền nhà", "30", BudgetPeriod.MONTHLY, "Thuê nhà"),
                item("Ăn uống hằng tuần", "35", BudgetPeriod.WEEKLY, "Ăn uống"),
                item("Di chuyển", "8", BudgetPeriod.MONTHLY, "Di chuyển"),
                item("Học tập", "10", BudgetPeriod.MONTHLY, "Giáo dục"),
                item("Giải trí", "5", BudgetPeriod.MONTHLY, "Giãi trí"),
                item("Mua sắm", "5", BudgetPeriod.MONTHLY, "Mua sắm"));

        save("Người đi làm độc thân",
                "Phân bổ cân bằng cho người đi làm sống một mình, để dành khoảng 30% thu nhập.",
                item("Tiền nhà", "25", BudgetPeriod.MONTHLY, "Thuê nhà"),
                item("Hoá đơn sinh hoạt", "7", BudgetPeriod.MONTHLY, bills.toArray(String[]::new)),
                item("Ăn uống", "15", BudgetPeriod.MONTHLY, "Ăn uống"),
                item("Di chuyển", "7", BudgetPeriod.MONTHLY, "Di chuyển"),
                item("Mua sắm", "7", BudgetPeriod.MONTHLY, "Mua sắm"),
                item("Giải trí", "5", BudgetPeriod.MONTHLY, "Giãi trí"),
                item("Sức khoẻ", "4", BudgetPeriod.MONTHLY, "Sức khoẻ"));

        save("Gia đình",
                "Cho hộ gia đình có con nhỏ: ưu tiên nhà ở, ăn uống, giáo dục và bảo hiểm.",
                item("Tiền nhà", "25", BudgetPeriod.MONTHLY, "Thuê nhà"),
                item("Ăn uống", "20", BudgetPeriod.MONTHLY, "Ăn uống"),
                item("Hoá đơn sinh hoạt", "8", BudgetPeriod.MONTHLY, bills.toArray(String[]::new)),
                item("Giáo dục", "10", BudgetPeriod.MONTHLY, "Giáo dục"),
                item("Gia đình", "5", BudgetPeriod.MONTHLY, "Gia đình"),
                item("Sức khoẻ", "5", BudgetPeriod.MONTHLY, "Sức khoẻ"),
                item("Di chuyển", "7", BudgetPeriod.MONTHLY, "Di chuyển"),
                item("Bảo hiểm", "5", BudgetPeriod.MONTHLY, "Bảo hểm"));
    }

    private void save(String name, String description, BudgetTemplateItem... items) {
        BudgetTemplate template = BudgetTemplate.builder().name(name).description(description).build();
        template.replaceItems(Arrays.asList(items));
        templateRepository.save(template);
    }

    private BudgetTemplateItem item(String name, String percent, BudgetPeriod period, String... categoryNames) {
        Set<Category> categories = new HashSet<>();
        for (String n : categoryNames) {
            Category c = categoriesByName.get(n);
            if (c != null) {
                categories.add(c);
            }
        }
        return BudgetTemplateItem.builder()
                .name(name)
                .percent(new BigDecimal(percent))
                .period(period)
                .categories(categories)
                .build();
    }
}
