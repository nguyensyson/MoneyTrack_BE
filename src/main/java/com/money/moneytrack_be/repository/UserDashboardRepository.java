package com.money.moneytrack_be.repository;

import com.money.moneytrack_be.entity.User;
import com.money.moneytrack_be.entity.UserDashboard;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserDashboardRepository extends JpaRepository<UserDashboard, Long> {

    Optional<UserDashboard> findByUser(User user);
}
