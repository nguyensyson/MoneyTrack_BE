package com.money.moneytrack_be.service;

import com.money.moneytrack_be.dto.request.DashboardTemplateRequest;
import com.money.moneytrack_be.dto.response.DashboardTemplateResponse;
import com.money.moneytrack_be.dto.response.DashboardWidgetResponse;
import com.money.moneytrack_be.entity.DashboardTemplate;
import com.money.moneytrack_be.entity.DashboardTemplateWidget;
import com.money.moneytrack_be.enums.DeleteFlag;
import com.money.moneytrack_be.exception.BadRequestException;
import com.money.moneytrack_be.exception.ResourceNotFoundException;
import com.money.moneytrack_be.repository.DashboardTemplateRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class DashboardTemplateService {

    private final DashboardTemplateRepository templateRepository;
    private final DashboardLayoutSupport layoutSupport;

    /** Templates users can apply: active ones, without widgets an admin turned off. */
    @Transactional(readOnly = true)
    public List<DashboardTemplateResponse> getActiveTemplates() {
        Set<String> active = layoutSupport.activeCodes();
        return templateRepository.findByActiveTrueAndDeleteFlagOrderByIdAsc(DeleteFlag.ACTIVE).stream()
                .map(t -> toResponse(t, active, false))
                .filter(t -> !t.getWidgets().isEmpty())
                .toList();
    }

    @Transactional(readOnly = true)
    public List<DashboardTemplateResponse> getAllTemplates() {
        Set<String> active = layoutSupport.activeCodes();
        return templateRepository.findByDeleteFlagOrderByIdAsc(DeleteFlag.ACTIVE).stream()
                .map(t -> toResponse(t, active, true))
                .toList();
    }

    @Transactional
    public DashboardTemplateResponse create(DashboardTemplateRequest request) {
        String name = request.getName().trim();
        if (templateRepository.existsByNameIgnoreCaseAndDeleteFlag(name, DeleteFlag.ACTIVE)) {
            throw new BadRequestException("Đã có mẫu tên \"" + name + "\"");
        }
        DashboardTemplate template = DashboardTemplate.builder()
                .name(name)
                .description(blankToNull(request.getDescription()))
                .active(request.getActive() == null || request.getActive())
                .build();
        template.replaceWidgets(layoutSupport.toPlacements(request.getWidgets(), DashboardTemplateWidget::new));
        return save(template);
    }

    @Transactional
    public DashboardTemplateResponse update(Long id, DashboardTemplateRequest request) {
        DashboardTemplate template = getTemplate(id);
        String name = request.getName().trim();
        if (templateRepository.existsByNameIgnoreCaseAndDeleteFlagAndIdNot(name, DeleteFlag.ACTIVE, id)) {
            throw new BadRequestException("Đã có mẫu tên \"" + name + "\"");
        }
        if (request.getActive() != null) {
            changeActive(template, request.getActive());
        }
        template.setName(name);
        template.setDescription(blankToNull(request.getDescription()));
        template.replaceWidgets(layoutSupport.toPlacements(request.getWidgets(), DashboardTemplateWidget::new));
        return save(template);
    }

    @Transactional
    public DashboardTemplateResponse setActive(Long id, boolean active) {
        DashboardTemplate template = getTemplate(id);
        changeActive(template, active);
        return save(template);
    }

    @Transactional
    public DashboardTemplateResponse setDefault(Long id) {
        DashboardTemplate template = getTemplate(id);
        if (!template.isActive()) {
            throw new BadRequestException("Hãy bật hiển thị mẫu trước khi đặt làm mặc định");
        }
        templateRepository.findByDefaultTemplateTrueAndDeleteFlagOrderByIdAsc(DeleteFlag.ACTIVE)
                .forEach(t -> t.setDefaultTemplate(false));
        template.setDefaultTemplate(true);
        return save(template);
    }

    @Transactional
    public void delete(Long id) {
        DashboardTemplate template = getTemplate(id);
        if (template.isDefaultTemplate()) {
            throw new BadRequestException("Không thể xoá mẫu mặc định. Hãy đặt mẫu khác làm mặc định trước");
        }
        template.setDeleteFlag(DeleteFlag.DELETED);
        templateRepository.save(template);
    }

    private void changeActive(DashboardTemplate template, boolean active) {
        if (!active && template.isDefaultTemplate()) {
            throw new BadRequestException("Không thể ẩn mẫu mặc định. Hãy đặt mẫu khác làm mặc định trước");
        }
        template.setActive(active);
    }

    private DashboardTemplateResponse save(DashboardTemplate template) {
        return toResponse(templateRepository.save(template), layoutSupport.activeCodes(), true);
    }

    private DashboardTemplate getTemplate(Long id) {
        return templateRepository.findByIdAndDeleteFlag(id, DeleteFlag.ACTIVE)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy mẫu dashboard với id: " + id));
    }

    private static DashboardTemplateResponse toResponse(DashboardTemplate t, Set<String> activeCodes,
                                                        boolean includeUnavailable) {
        List<DashboardWidgetResponse> widgets = t.getWidgets().stream()
                .filter(w -> includeUnavailable || activeCodes.contains(w.getWidgetCode()))
                .map(w -> DashboardWidgetResponse.from(w, activeCodes.contains(w.getWidgetCode())))
                .toList();
        return DashboardTemplateResponse.builder()
                .id(t.getId())
                .name(t.getName())
                .description(t.getDescription())
                .active(t.isActive())
                .defaultTemplate(t.isDefaultTemplate())
                .widgets(widgets)
                .build();
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
