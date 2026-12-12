package com.money.moneytrack_be.repository;

import com.money.moneytrack_be.entity.BudgetTemplate;
import com.money.moneytrack_be.enums.DeleteFlag;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BudgetTemplateRepository extends JpaRepository<BudgetTemplate, Long> {

    List<BudgetTemplate> findByDeleteFlagOrderByIdAsc(DeleteFlag deleteFlag);

    List<BudgetTemplate> findByActiveTrueAndDeleteFlagOrderByIdAsc(DeleteFlag deleteFlag);

    Optional<BudgetTemplate> findByIdAndDeleteFlag(Long id, DeleteFlag deleteFlag);

    boolean existsByNameIgnoreCaseAndDeleteFlag(String name, DeleteFlag deleteFlag);

    boolean existsByNameIgnoreCaseAndDeleteFlagAndIdNot(String name, DeleteFlag deleteFlag, Long id);

    long countByDeleteFlag(DeleteFlag deleteFlag);

    long countByActiveTrueAndDeleteFlag(DeleteFlag deleteFlag);
}
