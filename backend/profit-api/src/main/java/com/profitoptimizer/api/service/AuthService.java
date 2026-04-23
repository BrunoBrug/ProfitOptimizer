package com.profitoptimizer.api.service;

import com.profitoptimizer.api.dto.AuthResponse;
import com.profitoptimizer.api.dto.LoginRequest;
import com.profitoptimizer.api.dto.RegisterRequest;
import com.profitoptimizer.persistence.entity.*;
import com.profitoptimizer.persistence.repository.*;
import com.profitoptimizer.shared.exception.ApiException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;

@Service
public class AuthService {

    private final UserRepository userRepo;
    private final OrganizationRepository orgRepo;
    private final OrganizationMemberRepository memberRepo;
    private final RefreshTokenRepository tokenRepo;
    private final PasswordEncoder encoder;
    private final TokenService tokenService;
    private final SecureRandom random = new SecureRandom();

    public AuthService(UserRepository userRepo, OrganizationRepository orgRepo,
                       OrganizationMemberRepository memberRepo,
                       RefreshTokenRepository tokenRepo,
                       PasswordEncoder encoder, TokenService tokenService) {
        this.userRepo = userRepo;
        this.orgRepo = orgRepo;
        this.memberRepo = memberRepo;
        this.tokenRepo = tokenRepo;
        this.encoder = encoder;
        this.tokenService = tokenService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest req) {
        if (userRepo.existsByEmail(req.email())) {
            throw ApiException.badRequest("E-mail já cadastrado");
        }

        User user = new User();
        user.setEmail(req.email());
        user.setPasswordHash(encoder.encode(req.password()));
        user.setName(req.name());
        User savedUser = userRepo.save(user);

        Organization org = new Organization();
        org.setName(req.organizationName());
        Organization savedOrg = orgRepo.save(org);

        OrganizationMember member = new OrganizationMember();
        member.setOrgId(savedOrg.getId());
        member.setUserId(savedUser.getId());
        member.setRole(OrganizationMember.Role.owner);
        OrganizationMember savedMember = memberRepo.save(member);

        return buildAuthResponse(savedUser, savedOrg.getId(), "owner");
    }

    @Transactional
    public AuthResponse login(LoginRequest req) {
        User user = userRepo.findByEmail(req.email())
                .orElseThrow(() -> ApiException.unauthorized("Credenciais inválidas"));

        if (!encoder.matches(req.password(), user.getPasswordHash())) {
            throw ApiException.unauthorized("Credenciais inválidas");
        }

        user.setLastLoginAt(Instant.now());
        User savedUser = userRepo.save(user);

        tokenRepo.revokeAllByUserId(savedUser.getId());

        OrganizationMember member = memberRepo.findByUserId(savedUser.getId()).stream()
                .findFirst()
                .orElseThrow(() -> ApiException.unauthorized("Usuário sem organização"));

        return buildAuthResponse(savedUser, member.getOrgId(), member.getRole().name());
    }

    private AuthResponse buildAuthResponse(User user, Long orgId, String role) {
        String accessToken = tokenService.generateAccessToken(user.getId(), orgId, role);
        String rawRefresh = generateRawToken();
        String refreshHash = sha256(rawRefresh);

        RefreshToken rt = new RefreshToken();
        rt.setUserId(user.getId());
        rt.setTokenHash(refreshHash);
        rt.setExpiresAt(Instant.now().plus(7, ChronoUnit.DAYS));
        tokenRepo.save(rt);

        return new AuthResponse(accessToken, rawRefresh, user.getId(), orgId, role, user.getName());
    }

    private String generateRawToken() {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String sha256(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(input.getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(hash);
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }
}
