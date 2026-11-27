package com.pki.ca.repository;

import com.pki.ca.entity.CertificateApplication;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CertificateApplicationRepository extends JpaRepository<CertificateApplication, Long> {
    List<CertificateApplication> findByStudentIdOrderByCreatedAtDesc(Long studentId);

    List<CertificateApplication> findByStatusOrderByCreatedAtAsc(String status);

    List<CertificateApplication> findAllByOrderByCreatedAtDesc();

    boolean existsByStudentIdAndCertTypeAndStatus(Long studentId, String certType, String status);

    long countByStatus(String status);
}
