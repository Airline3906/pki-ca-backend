package com.pki.ca.common;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 管理端职务（精简）：系统管理员 / 业务管理员。
 */
public enum AdminRole {
    SUPER_ADMIN("系统管理员", Set.of(
            "dashboard", "colleges", "students", "seals", "seal-positions",
            "applications", "certificates", "settings", "admin-users", "audit")),
    /** 日常业务：学籍、印章、申请审批、证书签发 */
    OPERATOR("业务管理员", Set.of(
            "dashboard", "colleges", "students", "seals", "seal-positions",
            "applications", "certificates", "audit"));

    private final String label;
    private final Set<String> permissions;

    AdminRole(String label, Set<String> permissions) {
        this.label = label;
        this.permissions = permissions;
    }

    public String getLabel() {
        return label;
    }

    public Set<String> getPermissions() {
        return permissions;
    }

    public boolean has(String permission) {
        return permissions.contains(permission);
    }

    public static AdminRole fromCode(String code) {
        if (code == null || code.isBlank()) {
            return SUPER_ADMIN;
        }
        String normalized = code.trim().toUpperCase();
        // 兼容旧职务拆分
        return switch (normalized) {
            case "SUPER_ADMIN", "ADMIN" -> SUPER_ADMIN;
            case "OPERATOR", "STUDENT_ADMIN", "SEAL_ADMIN", "ISSUER", "AUDITOR", "STAFF" -> OPERATOR;
            default -> {
                try {
                    yield AdminRole.valueOf(normalized);
                } catch (Exception e) {
                    throw new BusinessException("未知职务: " + code);
                }
            }
        };
    }

    public static boolean isAdminRole(String code) {
        if (code == null) return false;
        try {
            fromCode(code);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public static List<Map<String, Object>> catalog() {
        return Arrays.stream(values()).map(r -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("code", r.name());
            m.put("label", r.label);
            m.put("permissions", r.permissions);
            return m;
        }).toList();
    }
}
