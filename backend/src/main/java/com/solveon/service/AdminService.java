package com.solveon.service;

import com.solveon.dto.PagedResponse;
import com.solveon.dto.admin.CreateReportRequest;
import com.solveon.dto.admin.CreateReportRequest.*;
import com.solveon.dto.user.UserProfileDto;
import com.solveon.entity.*;
import com.solveon.exception.BadRequestException;
import com.solveon.exception.ResourceNotFoundException;
import com.solveon.mapper.DtoMapper;
import com.solveon.repository.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class AdminService {

    private final UserRepository userRepository;
    private final ProblemRepository problemRepository;
    private final SolutionRepository solutionRepository;
    private final ReportRepository reportRepository;
    private final UserService userService;

    public AdminService(
            UserRepository userRepository,
            ProblemRepository problemRepository,
            SolutionRepository solutionRepository,
            ReportRepository reportRepository,
            UserService userService) {
        this.userRepository = userRepository;
        this.problemRepository = problemRepository;
        this.solutionRepository = solutionRepository;
        this.reportRepository = reportRepository;
        this.userService = userService;
    }

    @Transactional
    public ReportDto createReport(Long reporterId, CreateReportRequest req) {
        User reporter = userRepository.findById(reporterId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        boolean targetExists = switch (req.targetType()) {
            case PROBLEM -> problemRepository.existsById(req.targetId());
            case SOLUTION, AI_GUARDRAIL -> solutionRepository.existsById(req.targetId());
            case USER -> userRepository.existsById(req.targetId());
        };
        if (!targetExists) {
            throw new ResourceNotFoundException("Reported target does not exist");
        }

        Report report = new Report();
        report.setReporter(reporter);
        report.setTargetType(req.targetType());
        report.setTargetId(req.targetId());
        report.setReason(req.reason().trim());
        report.setDetails(req.details() != null ? req.details().trim() : null);
        report.setStatus(ReportStatus.PENDING);

        return DtoMapper.toReportDto(reportRepository.save(report));
    }

    @Transactional(readOnly = true)
    public AdminStatsDto getStats() {
        return new AdminStatsDto(
                userRepository.count(),
                userRepository.countByIsActiveTrue(),
                userRepository.countByIsSuspendedTrue(),
                problemRepository.count(),
                problemRepository.countByStatus(ProblemStatus.SOLVED),
                solutionRepository.count(),
                reportRepository.countByStatus(ReportStatus.PENDING)
        );
    }

    @Transactional(readOnly = true)
    public PagedResponse<UserProfileDto> listUsers(String q, int page, int size) {
        Page<User> result = userRepository.searchAdminUsers(
                q == null || q.isBlank() ? null : q.trim(),
                PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50))
        );
        List<UserProfileDto> dtos = result.getContent().stream()
                .map(u -> userService.buildProfileDto(u, true))
                .toList();
        return PagedResponse.from(result, dtos);
    }

    @Transactional
    public UserProfileDto suspendUser(Long targetUserId, Long adminId, SuspendUserRequest req) {
        if (targetUserId.equals(adminId)) {
            throw new BadRequestException("Administrators cannot suspend their own account");
        }
        User user = userRepository.findWithRolesById(targetUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        user.setIsSuspended(req.suspended());
        user.setSuspendedReason(req.suspended() && req.reason() != null ? req.reason().trim() : null);
        User saved = userRepository.save(user);
        return userService.buildProfileDto(saved, true);
    }

    @Transactional(readOnly = true)
    public PagedResponse<ReportDto> listReports(ReportStatus status, int page, int size) {
        PageRequest pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50));
        Page<Report> result = status != null
                ? reportRepository.findByStatusOrderByCreatedAtDesc(status, pageable)
                : reportRepository.findAllByOrderByCreatedAtDesc(pageable);

        List<ReportDto> dtos = result.getContent().stream()
                .map(DtoMapper::toReportDto)
                .toList();
        return PagedResponse.from(result, dtos);
    }

    @Transactional
    public ReportDto resolveReport(Long reportId, Long adminId, ResolveReportRequest req) {
        Report report = reportRepository.findById(reportId)
                .orElseThrow(() -> new ResourceNotFoundException("Report not found"));
        User admin = userRepository.findById(adminId)
                .orElseThrow(() -> new ResourceNotFoundException("Admin not found"));

        report.setStatus(req.status());
        report.setResolutionNotes(req.resolutionNotes());
        report.setResolvedBy(admin);
        report.setResolvedAt(Instant.now());

        return DtoMapper.toReportDto(reportRepository.save(report));
    }

    @Transactional
    public void removeProblem(Long problemId) {
        Problem problem = problemRepository.findById(problemId)
                .orElseThrow(() -> new ResourceNotFoundException("Problem not found"));
        problemRepository.delete(problem);
    }
}
