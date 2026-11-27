package com.pki.ca.repository;

import com.pki.ca.entity.SealPosition;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SealPositionRepository extends JpaRepository<SealPosition, Long> {
    Optional<SealPosition> findByCertType(String certType);
}
