package com.solveon.service;

import com.solveon.dto.auth.AuthResponse;
import com.solveon.entity.PhoneSession;
import com.solveon.entity.Role;
import com.solveon.entity.RoleName;
import com.solveon.entity.User;
import com.solveon.exception.BadRequestException;
import com.solveon.exception.ResourceNotFoundException;
import com.solveon.repository.PhoneSessionRepository;
import com.solveon.repository.RoleRepository;
import com.solveon.repository.UserRepository;
import com.solveon.security.JwtService;
import com.solveon.security.UserPrincipal;
import com.solveon.service.GoogleSheetsSyncService.SyncResult;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class PhoneAuthService {

    private final PhoneSessionRepository phoneSessionRepository;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final UserService userService;
    private final GoogleSheetsSyncService sheetsSyncService;

    public PhoneAuthService(
            PhoneSessionRepository phoneSessionRepository,
            UserRepository userRepository,
            RoleRepository roleRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            UserService userService,
            GoogleSheetsSyncService sheetsSyncService) {
        this.phoneSessionRepository = phoneSessionRepository;
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.userService = userService;
        this.sheetsSyncService = sheetsSyncService;
    }

    @Transactional
    public PhoneAuthResult loginWithPhone(String rawPhone, String displayName) {
        String normalized = normalizePhone(rawPhone);
        if (normalized.replaceAll("[^0-9]", "").length() < 7) {
            throw new BadRequestException("Please enter a valid phone number (at least 7 digits)");
        }

        User user = userRepository.findByPhoneNumber(normalized).orElseGet(() -> {
            Role userRole = roleRepository.findByName(RoleName.ROLE_USER)
                    .orElseThrow(() -> new ResourceNotFoundException("Default ROLE_USER not found"));

            String digits = normalized.replaceAll("[^0-9]", "");
            String suffix = digits.length() > 4 ? digits.substring(digits.length() - 4) : digits;
            String baseUsername = "solver_" + suffix;
            String candidate = baseUsername;
            int counter = 1;
            while (userRepository.existsByUsernameIgnoreCase(candidate)) {
                candidate = baseUsername + "_" + (++counter);
            }

            User u = new User();
            u.setUsername(candidate);
            u.setEmail(candidate + "@phone.solveon.local");
            u.setPhoneNumber(normalized);
            u.setPasswordHash(passwordEncoder.encode(UUID.randomUUID().toString()));
            u.setFullName(displayName != null && !displayName.isBlank() ? displayName.trim() : normalized);
            u.setSkills("Multi-Domain, AI & Community Solver");
            u.getRoles().add(userRole);
            return userRepository.save(u);
        });

        if (displayName != null && !displayName.isBlank()) {
            user.setFullName(displayName.trim());
            user = userRepository.save(user);
        }

        PhoneSession session = phoneSessionRepository.findByPhoneNumber(normalized)
                .orElseGet(PhoneSession::new);
        session.setPhoneNumber(normalized);
        session.setDisplayName(user.getFullName());
        session.setUser(user);
        session.setLastSeenAt(Instant.now());

        SyncResult syncResult = sheetsSyncService.syncPhoneEntry(session);
        session.setSyncedToSheet(syncResult.synced());
        session.setSheetSyncStatus(syncResult.statusMessage());
        PhoneSession savedSession = phoneSessionRepository.save(session);

        UserPrincipal principal = UserPrincipal.from(user);
        String token = jwtService.generateToken(principal);
        AuthResponse auth = new AuthResponse(
                token,
                "Bearer",
                jwtService.getExpirationMs(),
                userService.buildProfileDto(user, true)
        );

        return new PhoneAuthResult(
                auth,
                savedSession.getPhoneNumber(),
                savedSession.getSyncedToSheet(),
                savedSession.getSheetSyncStatus()
        );
    }

    @Transactional(readOnly = true)
    public List<PhoneSession> getRecentSessions() {
        return phoneSessionRepository.findTop20ByOrderByLastSeenAtDesc();
    }

    @Transactional
    public int resyncAllPending() {
        List<PhoneSession> all = phoneSessionRepository.findTop20ByOrderByLastSeenAtDesc();
        int synced = 0;
        for (PhoneSession s : all) {
            SyncResult res = sheetsSyncService.syncPhoneEntry(s);
            s.setSyncedToSheet(res.synced());
            s.setSheetSyncStatus(res.statusMessage());
            phoneSessionRepository.save(s);
            if (res.synced()) synced++;
        }
        return synced;
    }

    private String normalizePhone(String raw) {
        if (raw == null) return "";
        String cleaned = raw.trim().replaceAll("[^0-9+]", "");
        if (cleaned.startsWith("00")) {
            cleaned = "+" + cleaned.substring(2);
        }
        return cleaned;
    }

    public record PhoneAuthResult(
            AuthResponse auth,
            String phoneNumber,
            boolean syncedToSheet,
            String sheetSyncStatus
    ) {}
}
