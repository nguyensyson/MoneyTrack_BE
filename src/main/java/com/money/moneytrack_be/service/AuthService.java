package com.money.moneytrack_be.service;

import com.money.moneytrack_be.dto.response.AuthResponse;
import com.money.moneytrack_be.entity.Role;
import com.money.moneytrack_be.entity.User;
import com.money.moneytrack_be.enums.RoleName;
import com.money.moneytrack_be.exception.BadRequestException;
import com.money.moneytrack_be.repository.RoleRepository;
import com.money.moneytrack_be.repository.UserRepository;
import com.money.moneytrack_be.security.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final RoleRepository roleRepository;

    private Role findOrCreateRole(RoleName roleName) {
        return roleRepository.findByName(roleName)
                .orElseGet(() -> roleRepository.save(new Role(null, roleName)));
    }

    /** Registers a normal user and logs them in right away. */
    @Transactional
    public AuthResponse register(String email, String password, String name) {
        User user = createUser(email, password, name, RoleName.USER);
        return buildAuthResponse(user);
    }

    @Transactional
    public void registerAdmin(String email, String password, String name) {
        createUser(email, password, name, RoleName.ADMIN);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(String email, String password) {
        User user = userRepository.findByEmail(normalizeEmail(email))
                .orElseThrow(() -> new BadCredentialsException("Invalid email or password"));
        if (!passwordEncoder.matches(password, user.getPassword())) {
            throw new BadCredentialsException("Invalid email or password");
        }
        return buildAuthResponse(user);
    }

    private User createUser(String email, String password, String name, RoleName roleName) {
        String normalizedEmail = normalizeEmail(email);
        if (userRepository.findByEmail(normalizedEmail).isPresent()) {
            throw new BadRequestException("Email already in use: " + normalizedEmail);
        }
        User user = User.builder()
                .email(normalizedEmail)
                .password(passwordEncoder.encode(password))
                .name(name.trim())
                .roles(new HashSet<>(Set.of(findOrCreateRole(roleName))))
                .build();
        return userRepository.save(user);
    }

    private AuthResponse buildAuthResponse(User user) {
        List<String> roles = user.getRoles().stream()
                .map(role -> role.getName().name())
                .sorted()
                .toList();
        return new AuthResponse(jwtUtil.generateToken(user.getEmail()), roles, user.getName(), user.getEmail());
    }

    private static String normalizeEmail(String email) {
        return email == null ? null : email.trim();
    }
}
