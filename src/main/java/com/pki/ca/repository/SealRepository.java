package com.pki.ca.repository;

import com.pki.ca.entity.Seal;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SealRepository extends JpaRepository<Seal, Long> {
    List<Seal> findByCollegeId(Long collegeId);

    Optional<Seal> findFirstByCollegeIdAndTypeAndStatus(Long collegeId, String type, String status);
}
