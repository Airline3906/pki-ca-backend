package com.pki.ca.service;

import com.pki.ca.common.BusinessException;
import com.pki.ca.entity.CertificateApplication;
import com.pki.ca.entity.StudentNotification;
import com.pki.ca.repository.StudentNotificationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class StudentNotificationService {
    private final StudentNotificationRepository repository;

    public StudentNotificationService(StudentNotificationRepository repository) {
        this.repository = repository;
    }

    public void notifyApproved(CertificateApplication app) {
        String kind = "RENEW".equals(app.getApplyType()) ? "续签" : "签发";
        create(app.getStudentId(), "APPROVED",
                "申请已通过",
                "您的「" + app.getCertType() + "」" + kind + "申请已审批通过，证照已生成，可前往「我的电子证照」下载。",
                app.getId(), app.getCertificateId());
    }

    public void notifyRejected(CertificateApplication app) {
        create(app.getStudentId(), "REJECTED",
                "申请已驳回",
                "您的「" + app.getCertType() + "」申请已被驳回。原因：" + (app.getRejectReason() == null ? "未填写" : app.getRejectReason()),
                app.getId(), null);
    }

    public void notifyExpiry(Long studentId, Long certificateId, String certType, long daysLeft) {
        create(studentId, "EXPIRY",
                "证照即将过期",
                "您的「" + certType + "」将在 " + daysLeft + " 天后到期，请及时申请续签。",
                null, certificateId);
    }

    private void create(Long studentId, String type, String title, String content,
                        Long appId, Long certId) {
        StudentNotification n = new StudentNotification();
        n.setStudentId(studentId);
        n.setType(type);
        n.setTitle(title);
        n.setContent(content);
        n.setRelatedApplicationId(appId);
        n.setRelatedCertificateId(certId);
        n.setReadFlag(false);
        repository.save(n);
    }

    public List<Map<String, Object>> list(Long studentId) {
        return repository.findByStudentIdOrderByCreatedAtDesc(studentId).stream().map(this::toDto).toList();
    }

    public long unreadCount(Long studentId) {
        return repository.countByStudentIdAndReadFlagFalse(studentId);
    }

    @Transactional
    public void markRead(Long studentId, Long id) {
        StudentNotification n = repository.findById(id)
                .orElseThrow(() -> new BusinessException("通知不存在"));
        if (!studentId.equals(n.getStudentId())) {
            throw new BusinessException("无权操作该通知");
        }
        n.setReadFlag(true);
        repository.save(n);
    }

    @Transactional
    public void markAllRead(Long studentId) {
        repository.findByStudentIdOrderByCreatedAtDesc(studentId).forEach(n -> {
            if (!n.isReadFlag()) {
                n.setReadFlag(true);
                repository.save(n);
            }
        });
    }

    private Map<String, Object> toDto(StudentNotification n) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", n.getId());
        m.put("type", n.getType());
        m.put("title", n.getTitle());
        m.put("content", n.getContent());
        m.put("relatedApplicationId", n.getRelatedApplicationId());
        m.put("relatedCertificateId", n.getRelatedCertificateId());
        m.put("read", n.isReadFlag());
        m.put("createdAt", n.getCreatedAt() == null ? null : n.getCreatedAt().toString());
        return m;
    }
}
