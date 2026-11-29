package com.money.moneytrack_be.service;

import com.money.moneytrack_be.dto.request.BudgetTemplateRequest;
import com.money.moneytrack_be.dto.response.BudgetTemplateResponse;
import com.money.moneytrack_be.entity.BudgetTemplate;
import com.money.moneytrack_be.entity.BudgetTemplateItem;
import com.money.moneytrack_be.enums.DeleteFlag;
import com.money.moneytrack_be.exception.BadRequestException;
import com.money.moneytrack_be.exception.ResourceNotFoundException;
import com.money.moneytrack_be.repository.BudgetTemplateRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class BudgetTemplateService {

    private static final BigDecimal HUNDRED = new BigDecimal("100");

    private final BudgetTemplateRepository templateRepository;
    private final BudgetService budgetService;

    /** Templates visible to users. */
    @Transactional(readOnly = true)
    public List<BudgetTemplateResponse> getActiveTemplates() {
        return templateRepository.findByActiveTrueAndDeleteFlagOrderByIdAsc(DeleteFlag.ACTIVE).stream()
                .map(BudgetTemplateResponse::from)
                .toList();
    }

    /** All templates, including inactive ones (admin). */
    @Transactional(readOnly = true)
    public List<BudgetTemplateResponse> getAllTemplates() {
        return templateRepository.findByDeleteFlagOrderByIdAsc(DeleteFlag.ACTIVE).stream()
                .map(BudgetTemplateResponse::from)
                .toList();
    }

    @Transactional
    public BudgetTemplateResponse create(BudgetTemplateRequest request) {
        String name = request.getName().trim();
        if (templateRepository.existsByNameIgnoreCaseAndDeleteFlag(name, DeleteFlag.ACTIVE)) {
            throw new BadRequestException("Đã có mẫu tên \"" + name + "\"");
        }
        BudgetTemplate template = BudgetTemplate.builder()
                .name(name)
                .description(blankToNull(request.getDescription()))
                .active(request.getActive() == null || request.getActive())
                .build();
        template.replaceItems(buildItems(request));
        return BudgetTemplateResponse.from(templateRepository.save(template));
    }

    @Transactional
    public BudgetTemplateResponse update(Long id, BudgetTemplateRequest request) {
        BudgetTemplate template = getTemplate(id);
        String name = request.getName().trim();
        if (templateRepository.existsByNameIgnoreCaseAndDeleteFlagAndIdNot(name, DeleteFlag.ACTIVE, id)) {
            throw new BadRequestException("Đã có mẫu tên \"" + name + "\"");
        }
        template.setName(name);
        template.setDescription(blankToNull(request.getDescription()));
        if (request.getActive() != null) {
            template.setActive(request.getActive());
        }
        template.replaceItems(buildItems(request));
        return BudgetTemplateResponse.from(templateRepository.save(template));
    }

    @Transactional
    public BudgetTemplateResponse setActive(Long id, boolean active) {
        BudgetTemplate template = getTemplate(id);
        template.setActive(active);
        return BudgetTemplateResponse.from(templateRepository.save(template));
    }

    @Transactional
    public void delete(Long id) {
        BudgetTemplate template = getTemplate(id);
        template.setDeleteFlag(DeleteFlag.DELETED);
        templateRepository.save(template);
    }

    private List<BudgetTemplateItem> buildItems(BudgetTemplateRequest request) {
        Set<String> names = new HashSet<>();
        BigDecimal total = BigDecimal.ZERO;
        for (BudgetTemplateRequest.Item item : request.getItems()) {
            if (!names.add(item.getName().trim().toLowerCase(Locale.ROOT))) {
                throw new BadRequestException("Tên ngân sách \"" + item.getName().trim() + "\" bị trùng trong mẫu");
            }
            total = total.add(item.getPercent());
        }
        if (total.compareTo(HUNDRED) > 0) {
            throw new BadRequestException("Tổng tỷ lệ của mẫu là " + total.stripTrailingZeros().toPlainString()
                    + "%, không được vượt quá 100% thu nhập");
        }

        return request.getItems().stream()
                .map(item -> BudgetTemplateItem.builder()
                        .name(item.getName().trim())
                        .percent(item.getPercent())
                        .period(item.getPeriod())
                        .categories(budgetService.resolveCategories(item.getCategoryIds()))
                        .build())
                .toList();
    }

    private BudgetTemplate getTemplate(Long id) {
        return templateRepository.findByIdAndDeleteFlag(id, DeleteFlag.ACTIVE)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy mẫu ngân sách với id: " + id));
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
