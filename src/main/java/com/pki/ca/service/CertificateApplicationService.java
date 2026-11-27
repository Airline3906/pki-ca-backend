package com.pki.ca.service;

import com.pki.ca.common.BusinessException;
import com.pki.ca.entity.Certificate;
import com.pki.ca.entity.CertificateApplication;
import com.pki.ca.entity.Student;
import com.pki.ca.repository.CertificateApplicationRepository;
import com.pki.ca.repository.CertificateRepository;
import com.pki.ca.security.SecurityUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class CertificateApplicationService {
    private final CertificateApplicationRepository applicationRepository;
    private final CertificateRepository certificateRepository;
    private final StudentAuthService studentAuthService;
    private final CertTypeService certTypeService;
    private final CertificateService certificateService;
    private final AuditLogService auditLogService;
    private final StudentNotificationService notificationService;

    public CertificateApplicationService(CertificateApplicationRepository applicationRepository,
                                         CertificateRepository certificateRepository,
                                         StudentAuthService studentAuthService,
                                         CertTypeService certTypeService,
                                         CertificateService certificateService,
                                         AuditLogService auditLogService,
                                         StudentNotificationService notificationService) {
        this.applicationRepository = applicationRepository;
        this.certificateRepository = certificateRepository;
        this.studentAuthService = studentAuthService;
        this.certTypeService = certTypeService;
        this.certificateService = certificateService;
        this.auditLogService = auditLogService;
        this.notificationService = notificationService;
    }

    public List<Map<String, Object>> myApplications(String authHeader) {
        Student student = studentAuthService.requireStudent(authHeader);
        return applicationRepository.findByStudentIdOrderByCreatedAtDesc(student.getId())
                .stream().map(this::toDto).toList();
    }

    public Map<String, Object> submit(String authHeader, String certType, String reason) {
        return submitInternal(authHeader, certType, reason, "ISSUE", null);
    }

    public Map<String, Object> submitRenew(String authHeader, Long certificateId, String reason) {
        Student student = studentAuthService.requireStudent(authHeader);
        Certificate cert = certificateRepository.findById(certificateId)
                .orElseThrow(() -> new BusinessException("证照不存在"));
        if (!student.getId().equals(cert.getStudentId())) {
            throw new BusinessException("只能续签本人的证照");
        }
        if (!certificateService.canRenew(cert)) {
            throw new BusinessException("当前证照状态不可续签（" + certificateService.effectiveStatus(cert) + "）");
        }
        return submitInternal(authHeader, cert.getType(), reason, "RENEW", certificateId);
    }

    private Map<String, Object> submitInternal(String authHeader, String certType, String reason,
                                               String applyType, Long relatedCertificateId) {
        Student student = studentAuthService.requireStudent(authHeader);
        if (certType == null || certType.isBlank()) {
            throw new BusinessException("请选择证照类型");
        }
        String type = certType.trim();
        if (!certTypeService.list().contains(type)) {
            throw new BusinessException("不支持的证照类型: " + type);
        }
        if (applicationRepository.existsByStudentIdAndCertTypeAndStatus(student.getId(), type, "PENDING")) {
            throw new BusinessException("该类型已有待审批申请，请勿重复提交");
        }

        CertificateApplication app = new CertificateApplication();
        app.setStudentId(student.getId());
        app.setStudentNo(student.getStudentNo());
        app.setStudentName(student.getName());
        app.setCollegeId(student.getCollegeId());
        app.setCollegeName(student.getCollegeName());
        app.setCertType(type);
        app.setReason(reason == null ? "" : reason.trim());
        app.setApplyType(applyType);
        app.setRelatedCertificateId(relatedCertificateId);
        app.setStatus("PENDING");
        applicationRepository.save(app);
        auditLogService.log(("RENEW".equals(applyType) ? "学生申请续签: " : "学生申请证照: ")
                + student.getName() + " " + type, "成功");
        return toDto(app);
    }

    public List<Map<String, Object>> adminList(String status) {
        List<CertificateApplication> list;
        if (status != null && !status.isBlank() && !"ALL".equalsIgnoreCase(status)) {
            list = applicationRepository.findByStatusOrderByCreatedAtAsc(status.trim().toUpperCase());
        } else {
            list = applicationRepository.findAllByOrderByCreatedAtDesc();
        }
        return list.stream().map(this::toDto).toList();
    }

    public Map<String, Object> stats() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("pending", applicationRepository.countByStatus("PENDING"));
        m.put("issued", applicationRepository.countByStatus("ISSUED"));
        m.put("rejected", applicationRepository.countByStatus("REJECTED"));
        m.put("total", applicationRepository.count());
        return m;
    }

    @Transactional
    public Map<String, Object> approve(Long id, Map<String, Object> options) {
        CertificateApplication app = applicationRepository.findById(id)
                .orElseThrow(() -> new BusinessException("申请不存在"));
        if (!"PENDING".equals(app.getStatus())) {
            throw new BusinessException("仅待审批申请可同意签发");
        }

        boolean useSchoolSeal = bool(options, "useSchoolSeal", true);
        boolean usePrincipalSeal = bool(options, "usePrincipalSeal", true);
        boolean useQrCode = bool(options, "useQrCode", true);
        Integer validityDays = null;
        if (options != null && options.get("validityDays") != null) {
            try {
                validityDays = Integer.parseInt(String.valueOf(options.get("validityDays")));
            } catch (Exception ignored) {
            }
        }

        Map<String, Object> cert = certificateService.generate(new CertificateService.GenerateRequest(
                app.getStudentId(),
                app.getCertType(),
                useSchoolSeal,
                usePrincipalSeal,
                useQrCode,
                validityDays
        ));

        if ("RENEW".equals(app.getApplyType()) && app.getRelatedCertificateId() != null) {
            certificateService.markRenewed(app.getRelatedCertificateId());
        }

        app.setStatus("ISSUED");
        app.setReviewer(SecurityUtils.currentUsername());
        app.setReviewedAt(LocalDateTime.now());
        app.setCertificateId(cert.get("id") == null ? null : Long.valueOf(String.valueOf(cert.get("id"))));
        applicationRepository.save(app);
        auditLogService.log(("RENEW".equals(app.getApplyType()) ? "审批通过并续签: " : "审批通过并签发: ")
                + app.getStudentName() + " " + app.getCertType(), "成功");
        notificationService.notifyApproved(app);

        Map<String, Object> result = toDto(app);
        result.put("certificate", cert);
        return result;
    }

    @Transactional
    public Map<String, Object> reject(Long id, String rejectReason) {
        CertificateApplication app = applicationRepository.findById(id)
                .orElseThrow(() -> new BusinessException("申请不存在"));
        if (!"PENDING".equals(app.getStatus())) {
            throw new BusinessException("仅待审批申请可驳回");
        }
        if (rejectReason == null || rejectReason.isBlank()) {
            throw new BusinessException("请填写驳回原因");
        }
        app.setStatus("REJECTED");
        app.setRejectReason(rejectReason.trim());
        app.setReviewer(SecurityUtils.currentUsername());
        app.setReviewedAt(LocalDateTime.now());
        applicationRepository.save(app);
        auditLogService.log("驳回证照申请: " + app.getStudentName() + " " + app.getCertType(), "成功");
        notificationService.notifyRejected(app);
        return toDto(app);
    }

    private Map<String, Object> toDto(CertificateApplication app) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", app.getId());
        m.put("studentId", app.getStudentId());
        m.put("studentNo", app.getStudentNo());
        m.put("studentName", app.getStudentName());
        m.put("collegeId", app.getCollegeId());
        m.put("collegeName", app.getCollegeName());
        m.put("certType", app.getCertType());
        m.put("reason", app.getReason());
        m.put("applyType", app.getApplyType() == null ? "ISSUE" : app.getApplyType());
        m.put("applyTypeLabel", "RENEW".equals(app.getApplyType()) ? "续签" : "新办");
        m.put("relatedCertificateId", app.getRelatedCertificateId());
        m.put("status", app.getStatus());
        m.put("statusLabel", statusLabel(app.getStatus()));
        m.put("rejectReason", app.getRejectReason());
        m.put("reviewer", app.getReviewer());
        m.put("reviewedAt", app.getReviewedAt() == null ? null : app.getReviewedAt().toString());
        m.put("certificateId", app.getCertificateId());
        m.put("createdAt", app.getCreatedAt() == null ? null : app.getCreatedAt().toString());
        return m;
    }

    private static String statusLabel(String status) {
        return switch (status == null ? "" : status) {
            case "PENDING" -> "待审批";
            case "ISSUED" -> "已签发";
            case "REJECTED" -> "已驳回";
            default -> status;
        };
    }

    private static boolean bool(Map<String, Object> options, String key, boolean def) {
        if (options == null || !options.containsKey(key) || options.get(key) == null) return def;
        return Boolean.parseBoolean(String.valueOf(options.get(key)));
    }
}
