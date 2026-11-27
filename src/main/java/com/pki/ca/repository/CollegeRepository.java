package com.pki.ca.repository;

import com.pki.ca.entity.College;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CollegeRepository extends JpaRepository<College, Long> {
    Optional<College> findByCode(String code);

    Optional<College> findByName(String name);
}
