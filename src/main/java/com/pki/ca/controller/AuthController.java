package com.pki.ca.controller;

import com.pki.ca.common.ApiResponse;
import com.pki.ca.service.AuthService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public ApiResponse<Map<String, Object>> login(@RequestBody Map<String, String> body) {
        return ApiResponse.ok(authService.login(body.get("username"), body.get("password")));
    }

    @GetMapping("/me")
    public ApiResponse<Map<String, Object>> me(Authentication auth) {
        return ApiResponse.ok(authService.me(auth.getName()));
    }

    @PutMapping("/password")
    public ApiResponse<Void> password(Authentication auth, @RequestBody Map<String, String> body) {
        authService.changePassword(auth.getName(), body.get("oldPassword"), body.get("newPassword"));
        return ApiResponse.ok(null);
    }
}
