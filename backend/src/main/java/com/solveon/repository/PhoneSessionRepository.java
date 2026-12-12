package com.solveon.repository;

import com.solveon.entity.PhoneSession;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PhoneSessionRepository extends JpaRepository<PhoneSession, Long> {
    Optional<PhoneSession> findByPhoneNumber(String phoneNumber);
    List<PhoneSession> findTop20ByOrderByLastSeenAtDesc();
}
