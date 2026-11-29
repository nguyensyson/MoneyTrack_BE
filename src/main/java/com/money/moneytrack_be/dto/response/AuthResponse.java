package com.money.moneytrack_be.dto.response;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

@Data
@AllArgsConstructor
public class AuthResponse {
    private String token;
    private List<String> roles;
    /** Display name of the user. */
    private String username;
    private String email;
}
