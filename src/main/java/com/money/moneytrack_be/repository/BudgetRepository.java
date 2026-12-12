package com.money.moneytrack_be.repository;

import com.money.moneytrack_be.entity.Budget;
import com.money.moneytrack_be.entity.User;
import com.money.moneytrack_be.enums.DeleteFlag;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BudgetRepository extends JpaRepository<Budget, Long> {

    @EntityGraph(attributePaths = {"categories"})
    List<Budget> findByUserAndDeleteFlagOrderByIdAsc(User user, DeleteFlag deleteFlag);

    @EntityGraph(attributePaths = {"categories"})
    Optional<Budget> findByIdAndUserAndDeleteFlag(Long id, User user, DeleteFlag deleteFlag);

    boolean existsByUserAndNameIgnoreCaseAndDeleteFlag(User user, String name, DeleteFlag deleteFlag);

    boolean existsByUserAndNameIgnoreCaseAndDeleteFlagAndIdNot(User user, String name, DeleteFlag deleteFlag, Long id);

    long countByDeleteFlag(DeleteFlag deleteFlag);
}
