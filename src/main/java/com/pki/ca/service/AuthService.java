package com.pki.ca.service;

import com.pki.ca.common.AdminRole;
import com.pki.ca.common.BusinessException;
import com.pki.ca.entity.AdminUser;
import com.pki.ca.repository.AdminUserRepository;
import com.pki.ca.security.JwtTokenProvider;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

@Service
public class AuthService {
    private final AdminUserRepository adminUserRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final AuditLogService auditLogService;

    public AuthService(AdminUserRepository adminUserRepository, PasswordEncoder passwordEncoder,
                       JwtTokenProvider jwtTokenProvider, AuditLogService auditLogService) {
        this.adminUserRepository = adminUserRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenProvider = jwtTokenProvider;
        this.auditLogService = auditLogService;
    }

    public Map<String, Object> login(String username, String password) {
        AdminUser user = adminUserRepository.findByUsername(username)
                .orElseThrow(() -> new BusinessException("用户名或密码错误"));
        if (!passwordEncoder.matches(password, user.getPassword())) {
            auditLogService.log("登录系统", "失败");
            throw new BusinessException("用户名或密码错误");
        }
        if (!Boolean.TRUE.equals(user.getEnabled())) {
            throw new BusinessException("账号已停用，请联系系统管理员");
        }
        AdminRole role = AdminRole.fromCode(user.getRole());
        String token = jwtTokenProvider.createToken(user.getId(), user.getUsername(), role.name());
        auditLogService.log("登录系统(" + role.getLabel() + ")", "成功");
        Map<String, Object> result = new HashMap<>();
        result.put("token", token);
        result.put("expiresIn", 86400);
        result.put("user", Map.of(
                "id", user.getId(),
                "username", user.getUsername(),
                "displayName", user.getDisplayName() == null ? user.getUsername() : user.getDisplayName(),
                "role", role.name(),
                "roleLabel", role.getLabel(),
                "permissions", role.getPermissions()));
        return result;
    }

    public Map<String, Object> me(String username) {
        AdminUser user = adminUserRepository.findByUsername(username)
                .orElseThrow(() -> new BusinessException("用户不存在"));
        AdminRole role = AdminRole.fromCode(user.getRole());
        Map<String, Object> map = new HashMap<>();
        map.put("id", user.getId());
        map.put("username", user.getUsername());
        map.put("displayName", user.getDisplayName());
        map.put("role", role.name());
        map.put("roleLabel", role.getLabel());
        map.put("permissions", role.getPermissions());
        map.put("enabled", Boolean.TRUE.equals(user.getEnabled()));
        return map;
    }

    public void changePassword(String username, String oldPassword, String newPassword) {
        AdminUser user = adminUserRepository.findByUsername(username)
                .orElseThrow(() -> new BusinessException("用户不存在"));
        if (!passwordEncoder.matches(oldPassword, user.getPassword())) {
            throw new BusinessException("原密码错误");
        }
        user.setPassword(passwordEncoder.encode(newPassword));
        adminUserRepository.save(user);
        auditLogService.log("修改密码", "成功");
    }
}
