package com.pki.ca.service;

import com.pki.ca.common.BusinessException;
import com.pki.ca.common.CertTypes;
import com.pki.ca.entity.Certificate;
import com.pki.ca.entity.SealPosition;
import com.pki.ca.repository.CertificateRepository;
import com.pki.ca.repository.SealPositionRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class CertTypeService {
    private final SealPositionRepository sealPositionRepository;
    private final CertificateRepository certificateRepository;
    private final SealPositionService sealPositionService;
    private final AuditLogService auditLogService;

    public CertTypeService(SealPositionRepository sealPositionRepository,
                           CertificateRepository certificateRepository,
                           SealPositionService sealPositionService,
                           AuditLogService auditLogService) {
        this.sealPositionRepository = sealPositionRepository;
        this.certificateRepository = certificateRepository;
        this.sealPositionService = sealPositionService;
        this.auditLogService = auditLogService;
    }

    public List<String> list() {
        Set<String> types = new LinkedHashSet<>(CertTypes.ALL);
        for (SealPosition p : sealPositionRepository.findAll()) {
            if (p.getCertType() != null && !p.getCertType().isBlank()) {
                types.add(p.getCertType());
            }
        }
        return new ArrayList<>(types);
    }

    public List<Map<String, Object>> listWithStats() {
        List<Map<String, Object>> result = new ArrayList<>();
        for (String type : list()) {
            long count = certificateRepository.countByType(type);
            Certificate sample = certificateRepository.findFirstByTypeOrderByIssueTimeDesc(type).orElse(null);
            Map<String, Object> row = new java.util.LinkedHashMap<>();
            row.put("name", type);
            row.put("certificateCount", count);
            row.put("sampleCertId", sample == null ? 0 : sample.getId());
            row.put("builtin", CertTypes.ALL.contains(type));
            row.put("hasTemplate", sealPositionService.hasTemplate(type));
            result.add(row);
        }
        return result;
    }

    public List<String> add(String name) {
        if (name == null || name.isBlank()) {
            throw new BusinessException("证照类型名称不能为空");
        }
        String trimmed = name.trim();
        if (list().contains(trimmed)) {
            throw new BusinessException("该证照类型已存在");
        }
        sealPositionService.entity(trimmed);
        auditLogService.log("新增证照类型: " + trimmed, "成功");
        return list();
    }

    public List<String> remove(String name) {
        if (name == null || name.isBlank()) {
            throw new BusinessException("证照类型名称不能为空");
        }
        if (CertTypes.ALL.contains(name)) {
            throw new BusinessException("系统默认证照类型不可删除");
        }
        if (certificateRepository.countByType(name) > 0) {
            throw new BusinessException("该类型下仍有证照，无法删除");
        }
        try {
            sealPositionService.deleteTemplate(name);
        } catch (Exception ignored) {
        }
        sealPositionRepository.findByCertType(name).ifPresent(sealPositionRepository::delete);
        auditLogService.log("删除证照类型: " + name, "成功");
        return list();
    }
}
