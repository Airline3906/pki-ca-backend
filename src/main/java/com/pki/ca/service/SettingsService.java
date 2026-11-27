package com.pki.ca.service;

import com.pki.ca.config.AppProperties;
import com.pki.ca.entity.AdminUser;
import com.pki.ca.entity.SystemSettings;
import com.pki.ca.repository.AdminUserRepository;
import com.pki.ca.repository.SystemSettingsRepository;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

@Service
public class SettingsService {
    private final SystemSettingsRepository systemSettingsRepository;
    private final AdminUserRepository adminUserRepository;
    private final AppProperties appProperties;
    private final AuditLogService auditLogService;

    public SettingsService(SystemSettingsRepository systemSettingsRepository, AdminUserRepository adminUserRepository,
                           AppProperties appProperties, AuditLogService auditLogService) {
        this.systemSettingsRepository = systemSettingsRepository;
        this.adminUserRepository = adminUserRepository;
        this.appProperties = appProperties;
        this.auditLogService = auditLogService;
    }

    public Map<String, Object> get() {
        SystemSettings s = systemSettingsRepository.findAll().stream().findFirst().orElseGet(() -> {
            SystemSettings ns = new SystemSettings();
            ns.setVerifyBaseUrl(appProperties.getVerifyBaseUrl());
            return systemSettingsRepository.save(ns);
        });
        AdminUser admin = adminUserRepository.findByUsername("admin").orElse(null);
        Map<String, Object> map = new HashMap<>();
        map.put("username", admin == null ? "admin" : admin.getUsername());
        map.put("displayName", admin == null ? "系统管理员" : admin.getDisplayName());
        map.put("caName", s.getCaName());
        map.put("orgName", s.getOrgName());
        map.put("defaultValidityYears", s.getDefaultValidityYears());
        map.put("signAlgorithm", s.getSignAlgorithm());
        map.put("storageType", s.getStorageType());
        map.put("verifyBaseUrl", s.getVerifyBaseUrl());
        map.put("pdfTemplatePath", s.getPdfTemplatePath());
        map.put("enableAuditLog", s.getEnableAuditLog());
        map.put("maxUploadSizeMb", s.getMaxUploadSizeMb());
        return map;
    }

    public Map<String, Object> save(Map<String, Object> body) {
        SystemSettings s = systemSettingsRepository.findAll().stream().findFirst().orElse(new SystemSettings());
        if (body.get("displayName") != null) {
            adminUserRepository.findByUsername("admin").ifPresent(u -> {
                u.setDisplayName(String.valueOf(body.get("displayName")));
                adminUserRepository.save(u);
            });
        }
        if (body.get("caName") != null) s.setCaName(String.valueOf(body.get("caName")));
        if (body.get("orgName") != null) s.setOrgName(String.valueOf(body.get("orgName")));
        if (body.get("defaultValidityYears") != null) s.setDefaultValidityYears(Integer.valueOf(String.valueOf(body.get("defaultValidityYears"))));
        if (body.get("signAlgorithm") != null) s.setSignAlgorithm(String.valueOf(body.get("signAlgorithm")));
        if (body.get("storageType") != null) s.setStorageType(String.valueOf(body.get("storageType")));
        if (body.get("verifyBaseUrl") != null) s.setVerifyBaseUrl(String.valueOf(body.get("verifyBaseUrl")));
        if (body.get("pdfTemplatePath") != null) s.setPdfTemplatePath(String.valueOf(body.get("pdfTemplatePath")));
        if (body.get("enableAuditLog") != null) s.setEnableAuditLog(Boolean.valueOf(String.valueOf(body.get("enableAuditLog"))));
        if (body.get("maxUploadSizeMb") != null) s.setMaxUploadSizeMb(Integer.valueOf(String.valueOf(body.get("maxUploadSizeMb"))));
        systemSettingsRepository.save(s);
        auditLogService.log("保存系统设置", "成功");
        return get();
    }
}
