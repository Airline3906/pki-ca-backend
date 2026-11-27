package com.pki.ca.repository;

import com.pki.ca.entity.StudentNotification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StudentNotificationRepository extends JpaRepository<StudentNotification, Long> {
    List<StudentNotification> findByStudentIdOrderByCreatedAtDesc(Long studentId);

    long countByStudentIdAndReadFlagFalse(Long studentId);
}
