package com.pki.ca.service;

import com.pki.ca.common.BusinessException;
import com.pki.ca.config.AppProperties;
import com.pki.ca.entity.Certificate;
import com.pki.ca.entity.Student;
import com.pki.ca.repository.CertificateRepository;
import com.pki.ca.repository.StudentRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class StudentPortalService {
    private final StudentAuthService studentAuthService;
    private final CertificateRepository certificateRepository;
    private final CertificateService certificateService;
    private final StudentRepository studentRepository;
    private final PasswordEncoder passwordEncoder;
    private final AppProperties appProperties;

    public StudentPortalService(StudentAuthService studentAuthService,
                                CertificateRepository certificateRepository,
                                CertificateService certificateService,
                                StudentRepository studentRepository,
                                PasswordEncoder passwordEncoder,
                                AppProperties appProperties) {
        this.studentAuthService = studentAuthService;
        this.certificateRepository = certificateRepository;
        this.certificateService = certificateService;
        this.studentRepository = studentRepository;
        this.passwordEncoder = passwordEncoder;
        this.appProperties = appProperties;
    }

    public Map<String, Object> profile(String authHeader) {
        Student student = studentAuthService.requireStudent(authHeader);
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", student.getId());
        map.put("studentNo", student.getStudentNo());
        map.put("name", student.getName());
        map.put("gender", student.getGender());
        map.put("collegeId", student.getCollegeId());
        map.put("collegeName", student.getCollegeName());
        map.put("major", student.getMajor());
        map.put("duration", student.getDuration());
        map.put("enrollYear", student.getEnrollYear());
        map.put("graduateYear", student.getGraduateYear());
        map.put("certStatus", student.getCertStatus());
        map.put("photoUrl", student.getPhotoUrl());
        long certCount = certificateRepository.findByStudentIdOrderByIssueTimeDesc(student.getId()).size();
        map.put("certificateCount", certCount);
        return map;
    }

    public Map<String, Object> changePassword(String authHeader, String oldPassword, String newPassword) {
        Student student = studentAuthService.requireStudent(authHeader);
        if (oldPassword == null || newPassword == null || newPassword.length() < 6) {
            throw new BusinessException("新密码至少 6 位");
        }
        if (student.getPassword() == null || !passwordEncoder.matches(oldPassword, student.getPassword())) {
            throw new BusinessException("原密码不正确");
        }
        student.setPassword(passwordEncoder.encode(newPassword));
        studentRepository.save(student);
        return Map.of("success", true, "message", "密码修改成功");
    }

    public List<Map<String, Object>> myCertificates(String authHeader) {
        Student student = studentAuthService.requireStudent(authHeader);
        List<Certificate> list = certificateRepository.findByStudentIdOrderByIssueTimeDesc(student.getId());
        List<Map<String, Object>> result = new ArrayList<>();
        for (Certificate cert : list) {
            result.add(toBrief(cert));
        }
        return result;
    }

    public Map<String, Object> certificateDetail(String authHeader, Long certId) {
        Student student = studentAuthService.requireStudent(authHeader);
        Certificate cert = certificateRepository.findById(certId)
                .orElseThrow(() -> new BusinessException("证照不存在"));
        if (!student.getId().equals(cert.getStudentId())) {
            throw new BusinessException("无权查看该证照");
        }
        Map<String, Object> map = toBrief(cert);
        map.put("studentNo", cert.getStudentNo());
        map.put("name", cert.getName());
        map.put("collegeName", cert.getCollegeName());
        map.put("signAlgorithm", cert.getSignAlgorithm());
        map.put("verifyUrl", certificateService.buildVerifyUrl(cert.getVerifyToken()));
        return map;
    }

    public byte[] downloadMyCertificate(String authHeader, Long certId) {
        Student student = studentAuthService.requireStudent(authHeader);
        Certificate cert = certificateRepository.findById(certId)
                .orElseThrow(() -> new BusinessException("证照不存在"));
        if (!student.getId().equals(cert.getStudentId())) {
            throw new BusinessException("无权下载该证照");
        }
        return certificateService.downloadPdf(certId);
    }

    public byte[] qrcodeMyCertificate(String authHeader, Long certId) throws Exception {
        Student student = studentAuthService.requireStudent(authHeader);
        Certificate cert = certificateRepository.findById(certId)
                .orElseThrow(() -> new BusinessException("证照不存在"));
        if (!student.getId().equals(cert.getStudentId())) {
            throw new BusinessException("无权查看该证照");
        }
        return certificateService.previewQr(certId);
    }

    /** 30 天内到期或已过期但仍可续签的证照提醒 */
    public List<Map<String, Object>> expiryReminders(String authHeader) {
        Student student = studentAuthService.requireStudent(authHeader);
        LocalDateTime now = LocalDateTime.now();
        List<Map<String, Object>> result = new ArrayList<>();
        for (Certificate cert : certificateRepository.findByStudentIdOrderByIssueTimeDesc(student.getId())) {
            if (!certificateService.canRenew(cert) || cert.getExpireTime() == null) continue;
            long days = ChronoUnit.DAYS.between(now.toLocalDate(), cert.getExpireTime().toLocalDate());
            if (days > 30) continue;
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("certId", cert.getId());
            m.put("type", cert.getType());
            m.put("expireTime", cert.getExpireTime().toString());
            m.put("daysLeft", days);
            m.put("level", days < 0 ? "expired" : (days <= 7 ? "urgent" : "warn"));
            m.put("message", days < 0
                    ? "「" + cert.getType() + "」已过期 " + Math.abs(days) + " 天，请尽快续签"
                    : "「" + cert.getType() + "」将在 " + days + " 天后到期，请及时续签");
            result.add(m);
        }
        return result;
    }

    public Map<String, Object> shareInfo(String authHeader, Long certId) {
        Student student = studentAuthService.requireStudent(authHeader);
        Certificate cert = certificateRepository.findById(certId)
                .orElseThrow(() -> new BusinessException("证照不存在"));
        if (!student.getId().equals(cert.getStudentId())) {
            throw new BusinessException("无权分享该证照");
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("title", student.getName() + "的" + cert.getType());
        m.put("summary", student.getCollegeName() + " · " + cert.getType()
                + " · 状态：" + certificateService.effectiveStatus(cert));
        m.put("verifyUrl", certificateService.buildVerifyUrl(cert.getVerifyToken()));
        m.put("shortVerifyUrl", cert.getShortCode() == null ? null
                : certificateService.buildShortVerifyUrl(cert.getShortCode()));
        m.put("shareText", "请点击链接核验电子证照真伪："
                + (cert.getShortCode() != null
                ? certificateService.buildShortVerifyUrl(cert.getShortCode())
                : certificateService.buildVerifyUrl(cert.getVerifyToken())));
        return m;
    }

    private Map<String, Object> toBrief(Certificate cert) {
        return certificateService.toDto(cert);
    }
}
