package com.pki.ca.repository;

import com.pki.ca.entity.Certificate;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CertificateRepository extends JpaRepository<Certificate, Long> {
    Optional<Certificate> findByVerifyToken(String verifyToken);

    Optional<Certificate> findByShortCode(String shortCode);

    List<Certificate> findByStudentIdOrderByIssueTimeDesc(Long studentId);

    long countByType(String type);

    Optional<Certificate> findFirstByTypeOrderByIssueTimeDesc(String type);

    List<Certificate> findByTypeOrderByIssueTimeDesc(String type);

    List<Certificate> findByStatusOrderByRevokedAtDesc(String status);

    List<Certificate> findByStatusOrderByIssueTimeDesc(String status);

    List<Certificate> findByStudentIdAndExpireTimeBetweenOrderByExpireTimeAsc(
            Long studentId, java.time.LocalDateTime from, java.time.LocalDateTime to);

    List<Certificate> findByStudentIdAndExpireTimeBeforeOrderByExpireTimeAsc(
            Long studentId, java.time.LocalDateTime before);
}
