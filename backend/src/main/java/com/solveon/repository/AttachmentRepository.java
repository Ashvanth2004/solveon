package com.solveon.repository;

import com.solveon.entity.Attachment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AttachmentRepository extends JpaRepository<Attachment, Long> {
    List<Attachment> findByProblemIdOrderByCreatedAtAsc(Long problemId);
    Optional<Attachment> findByStoredFileName(String storedFileName);
}
