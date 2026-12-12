package com.solveon.service;

import com.solveon.dto.auth.AuthResponse;
import com.solveon.dto.auth.LoginRequest;
import com.solveon.dto.auth.RegisterRequest;
import com.solveon.dto.user.UserProfileDto;
import com.solveon.entity.Role;
import com.solveon.entity.RoleName;
import com.solveon.entity.User;
import com.solveon.exception.ConflictException;
import com.solveon.exception.ResourceNotFoundException;
import com.solveon.repository.RoleRepository;
import com.solveon.repository.UserRepository;
import com.solveon.security.JwtService;
import com.solveon.security.UserPrincipal;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final UserService userService;

    public AuthService(
            UserRepository userRepository,
            RoleRepository roleRepository,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager,
            JwtService jwtService,
            UserService userService) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.userService = userService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest req) {
        String normalizedUsername = req.username().trim();
        String normalizedEmail = req.email().trim().toLowerCase();

        if (userRepository.existsByUsernameIgnoreCase(normalizedUsername)) {
            throw new ConflictException("Username '" + normalizedUsername + "' is already taken");
        }
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new ConflictException("An account with this email already exists");
        }

        Role userRole = roleRepository.findByName(RoleName.ROLE_USER)
                .orElseThrow(() -> new ResourceNotFoundException("Default ROLE_USER not found"));

        User user = new User();
        user.setUsername(normalizedUsername);
        user.setEmail(normalizedEmail);
        user.setPasswordHash(passwordEncoder.encode(req.password()));
        user.setFullName(req.fullName() != null ? req.fullName().trim() : normalizedUsername);
        user.setSkills(req.skills() != null ? req.skills().trim() : "");
        user.getRoles().add(userRole);

        User saved = userRepository.save(user);
        UserPrincipal principal = UserPrincipal.from(saved);
        String token = jwtService.generateToken(principal);
        UserProfileDto profile = userService.buildProfileDto(saved, true);

        return new AuthResponse(token, "Bearer", jwtService.getExpirationMs(), profile);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest req) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(req.identifier().trim(), req.password())
        );

        User user = userRepository.findByUsernameOrEmail(req.identifier().trim())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        UserPrincipal principal = UserPrincipal.from(user);
        String token = jwtService.generateToken(principal);
        UserProfileDto profile = userService.buildProfileDto(user, true);

        return new AuthResponse(token, "Bearer", jwtService.getExpirationMs(), profile);
    }

    @Transactional(readOnly = true)
    public UserProfileDto getCurrentUser(Long userId) {
        User user = userRepository.findWithRolesById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return userService.buildProfileDto(user, true);
    }

    @Transactional
    public AuthResponse guestSession() {
        User user = userRepository.findByUsernameIgnoreCase("alex_dev").orElseGet(() ->
                userRepository.findByUsernameIgnoreCase("guest_solver").orElseGet(() -> {
                    Role userRole = roleRepository.findByName(RoleName.ROLE_USER)
                            .orElseThrow(() -> new ResourceNotFoundException("Default ROLE_USER not found"));
                    User guest = new User();
                    guest.setUsername("guest_solver");
                    guest.setEmail("guest@solveon.local");
                    guest.setPasswordHash(passwordEncoder.encode("SolveonGuest123!"));
                    guest.setFullName("Guest Solver");
                    guest.setSkills("Multi-Domain, Problem Solving");
                    guest.getRoles().add(userRole);
                    return userRepository.save(guest);
                })
        );
        UserPrincipal principal = UserPrincipal.from(user);
        String token = jwtService.generateToken(principal);
        UserProfileDto profile = userService.buildProfileDto(user, true);
        return new AuthResponse(token, "Bearer", jwtService.getExpirationMs(), profile);
    }
}
