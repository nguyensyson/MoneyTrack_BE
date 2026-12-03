package com.money.moneytrack_be.repository;

import com.money.moneytrack_be.entity.DashboardTemplate;
import com.money.moneytrack_be.enums.DeleteFlag;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DashboardTemplateRepository extends JpaRepository<DashboardTemplate, Long> {

    List<DashboardTemplate> findByDeleteFlagOrderByIdAsc(DeleteFlag deleteFlag);

    List<DashboardTemplate> findByActiveTrueAndDeleteFlagOrderByIdAsc(DeleteFlag deleteFlag);

    List<DashboardTemplate> findByDefaultTemplateTrueAndDeleteFlagOrderByIdAsc(DeleteFlag deleteFlag);

    Optional<DashboardTemplate> findByIdAndDeleteFlag(Long id, DeleteFlag deleteFlag);

    boolean existsByNameIgnoreCaseAndDeleteFlag(String name, DeleteFlag deleteFlag);

    boolean existsByNameIgnoreCaseAndDeleteFlagAndIdNot(String name, DeleteFlag deleteFlag, Long id);
}
