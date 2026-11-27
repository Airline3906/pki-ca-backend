package com.pki.ca.service;

import com.pki.ca.repository.AuditLogRepository;
import com.pki.ca.repository.CertificateApplicationRepository;
import com.pki.ca.repository.CertificateRepository;
import com.pki.ca.repository.CollegeRepository;
import com.pki.ca.repository.StudentRepository;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class DashboardService {
    private final CollegeRepository collegeRepository;
    private final StudentRepository studentRepository;
    private final CertificateRepository certificateRepository;
    private final AuditLogRepository auditLogRepository;
    private final CertificateApplicationRepository applicationRepository;

    public DashboardService(CollegeRepository collegeRepository, StudentRepository studentRepository,
                            CertificateRepository certificateRepository, AuditLogRepository auditLogRepository,
                            CertificateApplicationRepository applicationRepository) {
        this.collegeRepository = collegeRepository;
        this.studentRepository = studentRepository;
        this.certificateRepository = certificateRepository;
        this.auditLogRepository = auditLogRepository;
        this.applicationRepository = applicationRepository;
    }

    public Map<String, Object> stats() {
        long issued = studentRepository.countByCertStatus("已签发");
        long total = studentRepository.count();
        Map<String, Object> map = new HashMap<>();
        map.put("collegeCount", collegeRepository.count());
        map.put("studentCount", total);
        map.put("issuedCount", issued);
        map.put("pendingCount", Math.max(0, total - issued));
        map.put("certificateCount", certificateRepository.count());
        map.put("applicationPending", applicationRepository.countByStatus("PENDING"));
        return map;
    }

    public List<?> logs() {
        return auditLogRepository.findTop20ByOrderByTimeDesc();
    }
}
