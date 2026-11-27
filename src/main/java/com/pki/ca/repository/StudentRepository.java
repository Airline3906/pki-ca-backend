package com.pki.ca.repository;

import com.pki.ca.entity.Student;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface StudentRepository extends JpaRepository<Student, Long> {
    Optional<Student> findByStudentNo(String studentNo);

    boolean existsByStudentNo(String studentNo);

    List<Student> findByCollegeId(Long collegeId);

    @Query("SELECT s FROM Student s WHERE (:collegeId IS NULL OR s.collegeId = :collegeId) AND (:keyword = '' OR s.name LIKE %:keyword% OR s.studentNo LIKE %:keyword%)")
    List<Student> search(@Param("collegeId") Long collegeId, @Param("keyword") String keyword);

    long countByCertStatus(String certStatus);
}
