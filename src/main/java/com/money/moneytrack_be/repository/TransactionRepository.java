package com.money.moneytrack_be.repository;

import com.money.moneytrack_be.entity.Transaction;
import com.money.moneytrack_be.entity.User;
import com.money.moneytrack_be.enums.DeleteFlag;
import com.money.moneytrack_be.enums.TransactionType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public interface TransactionRepository extends JpaRepository<Transaction, Long> {

    /**
     * Active transactions of a user within a date range. When {@code categoryId} is given, matches the
     * category itself and all of its sub-categories. Ordering comes from the {@link Pageable}.
     */
    @Query(value = """
            SELECT t FROM Transaction t
            JOIN t.category c
            LEFT JOIN c.parent p
            WHERE t.user = :user
              AND t.deleteFlag = :deleteFlag
              AND t.date >= :startDate
              AND t.date <= :endDate
              AND (:categoryId IS NULL OR c.id = :categoryId OR p.id = :categoryId)
            """,
            countQuery = """
            SELECT COUNT(t) FROM Transaction t
            JOIN t.category c
            LEFT JOIN c.parent p
            WHERE t.user = :user
              AND t.deleteFlag = :deleteFlag
              AND t.date >= :startDate
              AND t.date <= :endDate
              AND (:categoryId IS NULL OR c.id = :categoryId OR p.id = :categoryId)
            """)
    Page<Transaction> findByUserAndDeleteFlagAndDateRangeAndOptionalCategory(
            @Param("user") User user,
            @Param("deleteFlag") DeleteFlag deleteFlag,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate,
            @Param("categoryId") Long categoryId,
            Pageable pageable
    );

    // SUM by transaction type for a user within a date range (for summary statistics)
    @Query("""
            SELECT COALESCE(SUM(t.amount), 0)
            FROM Transaction t
            WHERE t.user = :user
              AND t.deleteFlag = :deleteFlag
              AND t.type = :type
              AND t.date >= :startDate
              AND t.date <= :endDate
            """)
    BigDecimal sumByUserAndTypeAndDeleteFlagAndDateRange(
            @Param("user") User user,
            @Param("type") TransactionType type,
            @Param("deleteFlag") DeleteFlag deleteFlag,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );

    // Fetch all transactions of a type for a user in a date range (for parent-category grouping in stats)
    @Query("""
            SELECT t FROM Transaction t
            JOIN FETCH t.category c
            LEFT JOIN FETCH c.parent
            WHERE t.user = :user
              AND t.deleteFlag = :deleteFlag
              AND t.type = :type
              AND t.date >= :startDate
              AND t.date <= :endDate
            """)
    List<Transaction> findByUserAndTypeAndDeleteFlagAndDateRange(
            @Param("user") User user,
            @Param("type") TransactionType type,
            @Param("deleteFlag") DeleteFlag deleteFlag,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );

    /**
     * SUM of a user's transactions of a type within a date range whose category is one of
     * {@code categoryIds} or a sub-category of one of them (each transaction is counted once).
     */
    @Query("""
            SELECT COALESCE(SUM(t.amount), 0)
            FROM Transaction t
            JOIN t.category c
            LEFT JOIN c.parent p
            WHERE t.user = :user
              AND t.deleteFlag = :deleteFlag
              AND t.type = :type
              AND t.date >= :startDate
              AND t.date <= :endDate
              AND (c.id IN :categoryIds OR p.id IN :categoryIds)
            """)
    BigDecimal sumByUserAndTypeAndCategoriesAndDateRange(
            @Param("user") User user,
            @Param("type") TransactionType type,
            @Param("deleteFlag") DeleteFlag deleteFlag,
            @Param("categoryIds") java.util.Collection<Long> categoryIds,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );

    boolean existsByCategoryIdAndDeleteFlag(Long categoryId, DeleteFlag deleteFlag);

    long countByDeleteFlag(DeleteFlag deleteFlag);

    long countByDeleteFlagAndDateBetween(DeleteFlag deleteFlag, LocalDate startDate, LocalDate endDate);

    /** [year, month, transaction count, distinct user count] for active transactions in a date range. */
    @Query("""
            SELECT YEAR(t.date), MONTH(t.date), COUNT(t), COUNT(DISTINCT t.user.id)
            FROM Transaction t
            WHERE t.deleteFlag = :deleteFlag
              AND t.date >= :startDate
              AND t.date <= :endDate
            GROUP BY YEAR(t.date), MONTH(t.date)
            """)
    List<Object[]> countMonthlyActivity(
            @Param("deleteFlag") DeleteFlag deleteFlag,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );

    @Query("""
            SELECT COUNT(DISTINCT t.user.id) FROM Transaction t
            WHERE t.deleteFlag = :deleteFlag
              AND t.date >= :startDate
              AND t.date <= :endDate
            """)
    long countDistinctUsers(
            @Param("deleteFlag") DeleteFlag deleteFlag,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );

    /** [type, count] of active transactions. */
    @Query("SELECT t.type, COUNT(t) FROM Transaction t WHERE t.deleteFlag = :deleteFlag GROUP BY t.type")
    List<Object[]> countByType(@Param("deleteFlag") DeleteFlag deleteFlag);

    /**
     * [category id, name, type, parent id, parent name, parent type, count] of active transactions in a
     * date range, grouped by category; the caller folds sub-categories into their parent.
     */
    @Query("""
            SELECT c.id, c.name, c.type, p.id, p.name, p.type, COUNT(t)
            FROM Transaction t
            JOIN t.category c
            LEFT JOIN c.parent p
            WHERE t.deleteFlag = :deleteFlag
              AND t.date >= :startDate
              AND t.date <= :endDate
            GROUP BY c.id, c.name, c.type, p.id, p.name, p.type
            """)
    List<Object[]> countByCategory(
            @Param("deleteFlag") DeleteFlag deleteFlag,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );
}
