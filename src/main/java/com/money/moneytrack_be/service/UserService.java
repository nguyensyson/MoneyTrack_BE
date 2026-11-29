package com.money.moneytrack_be.service;

import com.money.moneytrack_be.dto.response.UserProfileResponse;
import com.money.moneytrack_be.entity.User;
import com.money.moneytrack_be.enums.RoleName;
import com.money.moneytrack_be.exception.ResourceNotFoundException;
import com.money.moneytrack_be.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public UserProfileResponse getProfile(String email) {
        return UserProfileResponse.from(getUser(email));
    }

    @Transactional
    public UserProfileResponse updateProfile(String email, String name) {
        User user = getUser(email);
        user.setName(name.trim());
        return UserProfileResponse.from(userRepository.save(user));
    }

    @Transactional(readOnly = true)
    public List<UserProfileResponse> getUsersByRole(RoleName role) {
        return userRepository.findDistinctByRoles_NameOrderByIdAsc(role).stream()
                .map(UserProfileResponse::from)
                .toList();
    }

    private User getUser(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + email));
    }
}
