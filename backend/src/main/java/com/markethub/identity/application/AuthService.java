
package com.markethub.identity.application;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

import com.markethub.identity.api.AuthResponse;
import com.markethub.identity.api.LoginRequest;
import com.markethub.identity.api.RegisterRequest;
import com.markethub.identity.api.ResetPasswordRequest;
import com.markethub.identity.domain.MarketHubPrincipal;
import com.markethub.identity.domain.UserStatus;
import com.markethub.identity.infrastructure.jpa.RoleEntity;
import com.markethub.identity.infrastructure.jpa.RoleRepository;
import com.markethub.identity.infrastructure.jpa.UserEntity;
import com.markethub.identity.infrastructure.jpa.UserIdentityEntity;
import com.markethub.identity.infrastructure.jpa.UserIdentityRepository;
import com.markethub.identity.infrastructure.jpa.UserRepository;
import com.markethub.identity.infrastructure.jpa.UserRoleEntity;
import com.markethub.identity.infrastructure.jpa.UserRoleRepository;
import com.markethub.security.JwtTokenService;
import com.markethub.security.SignedCsrfTokenService;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.mail.MailException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AuthService {

    private static final Logger logger = LoggerFactory.getLogger(AuthService.class);

    private static final String GOOGLE_PROVIDER = "GOOGLE";

    private final UserRepository userRepository;
    private final UserIdentityRepository userIdentityRepository;
    private final RoleRepository roleRepository;
    private final UserRoleRepository userRoleRepository;
    private final AuthenticationManager authenticationManager;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenService jwtTokenService;
    private final RefreshTokenService refreshTokenService;
    private final SignedCsrfTokenService csrfTokenService;
    private final IdentityActionTokenService actionTokenService;
    private final IdentityEmailService emailService;
    private final GoogleTokenVerifier googleTokenVerifier;

    public AuthService(
            UserRepository userRepository,
            UserIdentityRepository userIdentityRepository,
            RoleRepository roleRepository,
            UserRoleRepository userRoleRepository,
            AuthenticationManager authenticationManager,
            PasswordEncoder passwordEncoder,
            JwtTokenService jwtTokenService,
            RefreshTokenService refreshTokenService,
            SignedCsrfTokenService csrfTokenService,
            IdentityActionTokenService actionTokenService,
            IdentityEmailService emailService,
            GoogleTokenVerifier googleTokenVerifier) {

        this.userRepository = userRepository;
        this.userIdentityRepository = userIdentityRepository;
        this.roleRepository = roleRepository;
        this.userRoleRepository = userRoleRepository;
        this.authenticationManager = authenticationManager;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenService = jwtTokenService;
        this.refreshTokenService = refreshTokenService;
        this.csrfTokenService = csrfTokenService;
        this.actionTokenService = actionTokenService;
        this.emailService = emailService;
        this.googleTokenVerifier = googleTokenVerifier;
    }

    @Transactional
    public void register(RegisterRequest request) {

        String email = normalizeEmail(request.email());

        if (userRepository.existsByEmail(email)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "An account with this email already exists");
        }

        if (request.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Password must be at most 72 UTF-8 bytes");
        }

        RoleEntity customerRole = roleRepository.findByCode("CUSTOMER")
                .orElseThrow(() -> new IllegalStateException(
                        "CUSTOMER role is missing from the database"));

        UserEntity user = new UserEntity(
                email,
                passwordEncoder.encode(request.password()),
                request.displayName().trim());

        user.setStatus(UserStatus.PENDING_VERIFICATION);

        user = userRepository.saveAndFlush(user);

        userRoleRepository.save(new UserRoleEntity(user, customerRole));

        emailService.sendVerification(user);
    }

    public AuthSession login(LoginRequest request) {

        String email = normalizeEmail(request.email());

        Authentication authentication = authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(
                        email,
                        request.password()));

        MarketHubPrincipal principal =
                (MarketHubPrincipal) authentication.getPrincipal();

        UserEntity user = userRepository.findByIdWithRoles(principal.getUserId())
                .orElseThrow(() -> new IllegalStateException(
                        "Authenticated account was not found"));

        return createSession(principal, user);
    }

    @Transactional
    public AuthSession googleLogin(String idToken) {

        // Step 1: Verify the token issued by Google.
        GoogleTokenVerifier.GoogleUser googleUser =
                googleTokenVerifier.verify(idToken);

        String email = normalizeEmail(googleUser.email());
        String googleSubject = googleUser.subject();

        // Step 2: Check whether this Google identity is already linked.
        var existingIdentity = userIdentityRepository
                .findByProviderAndProviderUserId(
                        GOOGLE_PROVIDER,
                        googleSubject);

        if (existingIdentity.isPresent()) {

            UserEntity user = userRepository
                    .findByIdWithRoles(
                            existingIdentity.get().getUser().getId())
                    .orElseThrow(() -> new IllegalStateException(
                            "Google-linked account was not found"));

            if (user.getStatus() != UserStatus.ACTIVE) {
                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "This account is not active");
            }

            MarketHubPrincipal principal = buildPrincipal(user);

            return createSession(principal, user);
        }

        // Step 3: Do not silently link an existing password account.
        if (userRepository.existsByEmail(email)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "An account with this email already exists. " +
                    "Sign in using your existing login method first. " +
                    "Google account linking is not yet available.");
        }

        // Step 4: New Google users receive CUSTOMER role only.
        RoleEntity customerRole = roleRepository.findByCode("CUSTOMER")
                .orElseThrow(() -> new IllegalStateException(
                        "CUSTOMER role is missing from the database"));

        String displayName = resolveDisplayName(
                googleUser.name(),
                email);

        UserEntity user = new UserEntity(
                email,
                null,
                displayName);

        user.setStatus(UserStatus.ACTIVE);

        user = userRepository.saveAndFlush(user);

        userRoleRepository.save(
                new UserRoleEntity(user, customerRole));

        // Step 5: Save the Google identity separately.
        UserIdentityEntity identity = new UserIdentityEntity(
                user,
                GOOGLE_PROVIDER,
                googleSubject);

        userIdentityRepository.save(identity);

        // Step 6: Create the same MarketHub JWT session.
        MarketHubPrincipal principal = new MarketHubPrincipal(
                user.getId(),
                user.getEmail(),
                null,
                user.getDisplayName(),
                user.getStatus(),
                Set.of("CUSTOMER"));

        return createSession(principal, user);
    }

    public AuthSession refresh(String rawRefreshToken) {

        RefreshTokenService.RotationResult result =
                refreshTokenService.rotate(rawRefreshToken);

        if (result.state() != RefreshTokenService.RotationResult.State.SUCCESS) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Refresh token is invalid or expired");
        }

        return createSession(
                result.principal(),
                result.refreshToken());
    }

    public void logout(String rawRefreshToken) {
        refreshTokenService.revoke(rawRefreshToken);
    }

    @Transactional
    public void verifyEmail(String token) {

        UserEntity user = actionTokenService.consume(
                token,
                "EMAIL_VERIFICATION");

        if (user.getStatus() == UserStatus.PENDING_VERIFICATION) {
            user.setStatus(UserStatus.ACTIVE);
        }
    }

    public void requestPasswordReset(String email) {

        userRepository.findByEmailWithRoles(normalizeEmail(email))
                .ifPresent(user -> {

                    if (user.getStatus() == UserStatus.ACTIVE) {
                        try {
                            emailService.sendPasswordReset(user);
                        } catch (MailException exception) {
                            logger.error("Password reset email delivery failed");
                        }
                    }
                });
    }

    public void resendVerification(String email) {

        userRepository.findByEmailWithRoles(normalizeEmail(email))
                .ifPresent(user -> {

                    if (user.getStatus() == UserStatus.PENDING_VERIFICATION) {
                        try {
                            emailService.sendVerification(user);
                        } catch (MailException exception) {
                            logger.error("Verification email delivery failed");
                        }
                    }
                });
    }

    @Transactional
    public void resetPassword(ResetPasswordRequest request) {

        if (request.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Password must be at most 72 UTF-8 bytes");
        }

        UserEntity user = actionTokenService.consume(
                request.token(),
                "PASSWORD_RESET");

        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Password cannot be reset for this account");
        }

        user.setPasswordHash(passwordEncoder.encode(request.password()));

        refreshTokenService.revokeAllForUser(user.getId());
    }

    private MarketHubPrincipal buildPrincipal(UserEntity user) {

        Set<String> roleCodes = user.getUserRoles()
                .stream()
                .map(userRole -> userRole.getRole().getCode())
                .collect(Collectors.toSet());

        return new MarketHubPrincipal(
                user.getId(),
                user.getEmail(),
                user.getPasswordHash(),
                user.getDisplayName(),
                user.getStatus(),
                roleCodes);
    }

    private String resolveDisplayName(String googleName, String email) {

        String name = googleName == null ? "" : googleName.trim();

        if (name.isBlank()) {
            name = email.substring(0, email.indexOf('@'));
        }

        if (name.length() > 120) {
            name = name.substring(0, 120);
        }

        return name;
    }

    private AuthSession createSession(
            MarketHubPrincipal principal,
            UserEntity user) {

        JwtTokenService.IssuedAccessToken accessToken =
                jwtTokenService.issue(principal);

        RefreshTokenService.IssuedRefreshToken refreshToken =
                refreshTokenService.create(user);

        return session(principal, accessToken, refreshToken);
    }

    private AuthSession createSession(
            MarketHubPrincipal principal,
            RefreshTokenService.IssuedRefreshToken refreshToken) {

        JwtTokenService.IssuedAccessToken accessToken =
                jwtTokenService.issue(principal);

        return session(principal, accessToken, refreshToken);
    }

    private AuthSession session(
            MarketHubPrincipal principal,
            JwtTokenService.IssuedAccessToken accessToken,
            RefreshTokenService.IssuedRefreshToken refreshToken) {

        AuthResponse response = new AuthResponse(
                accessToken.value(),
                "Bearer",
                accessToken.expiresInSeconds(),
                new AuthResponse.UserSummary(
                        principal.getUserId(),
                        principal.getEmail(),
                        principal.getDisplayName(),
                        principal.getRoleCodes()));

        return new AuthSession(
                response,
                refreshToken.value(),
                refreshToken.lifetime(),
                csrfTokenService.create());
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    public record AuthSession(
            AuthResponse response,
            String refreshToken,
            java.time.Duration refreshLifetime,
            String csrfToken) {
    }
}
