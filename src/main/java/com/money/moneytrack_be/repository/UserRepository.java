package com.money.moneytrack_be.repository;

import com.money.moneytrack_be.entity.User;
import com.money.moneytrack_be.enums.RoleName;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    List<User> findDistinctByRoles_NameOrderByIdAsc(RoleName roleName);

    List<User> findTop5ByOrderByIdDesc();

    @Query("SELECT u.createdAt FROM User u WHERE u.createdAt >= :since")
    List<LocalDateTime> findCreatedAtSince(@Param("since") LocalDateTime since);
}
