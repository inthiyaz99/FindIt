package com.findit.findit.service;

import com.findit.findit.dto.AuthResponse;
import com.findit.findit.dto.LoginRequest;
import com.findit.findit.dto.RegisterRequest;
import com.findit.findit.dto.UserProfileResponse;
import com.findit.findit.entity.AuditEntityType;
import com.findit.findit.entity.Role;
import com.findit.findit.entity.User;
import com.findit.findit.entity.UserStatus;
import com.findit.findit.exception.BadRequestException;
import com.findit.findit.exception.DuplicateResourceException;
import com.findit.findit.repository.UserRepository;
import com.findit.findit.security.JwtService;
import com.findit.findit.security.UserPrincipal;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final AuditService auditService;

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager,
            JwtService jwtService,
            AuditService auditService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.auditService = auditService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (!request.password().equals(request.confirmPassword())) {
            throw new BadRequestException("Password and confirm password do not match.");
        }
        String normalizedEmail = request.email().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new DuplicateResourceException("An account with this email address already exists.");
        }

        User user = new User();
        user.setFullName(request.fullName().trim());
        user.setEmail(normalizedEmail);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(Role.USER);
        user.setStatus(UserStatus.ACTIVE);

        User saved = userRepository.save(user);
        auditService.record(AuditEntityType.USER, saved.getId(), "USER_REGISTERED",
                null, UserStatus.ACTIVE.name(), saved.getId(), "New account registered");

        String token = jwtService.generateToken(new UserPrincipal(saved));
        return new AuthResponse(token, UserProfileResponse.from(saved));
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();
        Authentication auth = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(normalizedEmail, request.password()));
        UserPrincipal principal = (UserPrincipal) auth.getPrincipal();
        User user = userRepository.findById(principal.getId())
                .orElseThrow();

        String token = jwtService.generateToken(principal);
        return new AuthResponse(token, UserProfileResponse.from(user));
    }
}
