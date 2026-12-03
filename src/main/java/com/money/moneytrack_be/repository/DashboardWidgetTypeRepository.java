package com.money.moneytrack_be.repository;

import com.money.moneytrack_be.entity.DashboardWidgetType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface DashboardWidgetTypeRepository extends JpaRepository<DashboardWidgetType, Long> {

    Optional<DashboardWidgetType> findByCode(String code);

    boolean existsByCode(String code);
}
