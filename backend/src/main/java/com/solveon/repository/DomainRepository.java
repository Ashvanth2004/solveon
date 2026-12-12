package com.solveon.repository;

import com.solveon.entity.Domain;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DomainRepository extends JpaRepository<Domain, Long> {
    Optional<Domain> findBySlugIgnoreCase(String slug);
    List<Domain> findAllByOrderByDisplayOrderAsc();
}
