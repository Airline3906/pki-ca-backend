package com.pki.ca.service;

import com.pki.ca.common.AdminRole;
import com.pki.ca.common.BusinessException;
import com.pki.ca.entity.AdminUser;
import com.pki.ca.repository.AdminUserRepository;
import com.pki.ca.security.SecurityUtils;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class AdminUserService {
    private final AdminUserRepository adminUserRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditLogService auditLogService;

    public AdminUserService(AdminUserRepository adminUserRepository, PasswordEncoder passwordEncoder,
                            AuditLogService auditLogService) {
        this.adminUserRepository = adminUserRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditLogService = auditLogService;
    }

    public List<Map<String, Object>> list() {
        return adminUserRepository.findAll().stream().map(this::toDto).toList();
    }

    public Map<String, Object> create(Map<String, Object> body) {
        String username = str(body.get("username"));
        String password = str(body.get("password"));
        String displayName = str(body.get("displayName"));
        String role = str(body.get("role"));
        if (username.isBlank() || password.isBlank()) {
            throw new BusinessException("用户名和密码不能为空");
        }
        if (password.length() < 6) {
            throw new BusinessException("密码至少 6 位");
        }
        if (adminUserRepository.findByUsername(username).isPresent()) {
            throw new BusinessException("用户名已存在");
        }
        AdminRole adminRole = AdminRole.fromCode(role.isBlank() ? "OPERATOR" : role);

        AdminUser user = new AdminUser();
        user.setUsername(username.trim());
        user.setPassword(passwordEncoder.encode(password));
        user.setDisplayName(displayName.isBlank() ? username : displayName);
        user.setRole(adminRole.name());
        user.setEnabled(true);
        adminUserRepository.save(user);
        auditLogService.log("创建管理员账号: " + username + " (" + adminRole.getLabel() + ")", "成功");
        return toDto(user);
    }

    public Map<String, Object> update(Long id, Map<String, Object> body) {
        AdminUser user = adminUserRepository.findById(id)
                .orElseThrow(() -> new BusinessException("账号不存在"));
        if (body.containsKey("displayName")) {
            user.setDisplayName(str(body.get("displayName")));
        }
        if (body.containsKey("role")) {
            user.setRole(AdminRole.fromCode(str(body.get("role"))).name());
        }
        if (body.containsKey("enabled")) {
            boolean enabled = Boolean.parseBoolean(String.valueOf(body.get("enabled")));
            if (!enabled && isLastSuperAdmin(user)) {
                throw new BusinessException("不能停用最后一个系统管理员");
            }
            if ("admin".equals(user.getUsername()) && !enabled) {
                throw new BusinessException("不能停用内置 admin 账号");
            }
            user.setEnabled(enabled);
        }
        if (body.containsKey("password")) {
            String password = str(body.get("password"));
            if (!password.isBlank()) {
                if (password.length() < 6) throw new BusinessException("密码至少 6 位");
                user.setPassword(passwordEncoder.encode(password));
            }
        }
        adminUserRepository.save(user);
        auditLogService.log("更新管理员账号: " + user.getUsername(), "成功");
        return toDto(user);
    }

    public void delete(Long id) {
        AdminUser user = adminUserRepository.findById(id)
                .orElseThrow(() -> new BusinessException("账号不存在"));
        if ("admin".equals(user.getUsername())) {
            throw new BusinessException("不能删除内置 admin 账号");
        }
        if (user.getUsername().equals(SecurityUtils.currentUsername())) {
            throw new BusinessException("不能删除当前登录账号");
        }
        if (isLastSuperAdmin(user)) {
            throw new BusinessException("不能删除最后一个系统管理员");
        }
        adminUserRepository.delete(user);
        auditLogService.log("删除管理员账号: " + user.getUsername(), "成功");
    }

    private boolean isLastSuperAdmin(AdminUser user) {
        if (!AdminRole.SUPER_ADMIN.name().equals(user.getRole())) {
            return false;
        }
        long count = adminUserRepository.findAll().stream()
                .filter(u -> AdminRole.SUPER_ADMIN.name().equals(u.getRole()))
                .filter(u -> Boolean.TRUE.equals(u.getEnabled()))
                .count();
        return count <= 1;
    }

    private Map<String, Object> toDto(AdminUser user) {
        AdminRole role = AdminRole.fromCode(user.getRole());
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", user.getId());
        m.put("username", user.getUsername());
        m.put("displayName", user.getDisplayName());
        m.put("role", role.name());
        m.put("roleLabel", role.getLabel());
        m.put("permissions", role.getPermissions());
        m.put("enabled", Boolean.TRUE.equals(user.getEnabled()));
        m.put("createdAt", user.getCreatedAt() == null ? null : user.getCreatedAt().toString());
        return m;
    }

    private static String str(Object v) {
        return v == null ? "" : String.valueOf(v).trim();
    }
}
