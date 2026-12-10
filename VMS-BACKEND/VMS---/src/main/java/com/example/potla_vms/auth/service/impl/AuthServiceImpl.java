package com.example.potla_vms.auth.service.impl;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.potla_vms.auth.dto.ChangePasswordRequest;
import com.example.potla_vms.auth.dto.ForgotPasswordRequest;
import com.example.potla_vms.auth.dto.LoginRequest;
import com.example.potla_vms.auth.dto.LoginResponse;
import com.example.potla_vms.auth.dto.ResetPasswordRequest;
import com.example.potla_vms.auth.dto.UpdateProfileRequest;
import com.example.potla_vms.auth.dto.UserProfileResponse;
import com.example.potla_vms.auth.dto.VerifyOtpRequest;
import com.example.potla_vms.auth.entity.PasswordResetToken;
import com.example.potla_vms.auth.entity.SecurityEventType;
import com.example.potla_vms.auth.entity.TokenPurpose;
import com.example.potla_vms.auth.entity.User;
import com.example.potla_vms.auth.entity.UserSession;
import com.example.potla_vms.auth.entity.UserStatus;
import com.example.potla_vms.auth.mapper.AuthMapper;
import com.example.potla_vms.auth.repository.PasswordResetTokenRepository;
import com.example.potla_vms.auth.repository.UserRepository;
import com.example.potla_vms.auth.service.AccountAccessGuard;
import com.example.potla_vms.auth.service.AuthService;
import com.example.potla_vms.auth.service.LoginHistoryService;
import com.example.potla_vms.auth.service.PermissionResolver;
import com.example.potla_vms.auth.service.SessionService;
import com.example.potla_vms.common.config.AppProperties;
import com.example.potla_vms.common.exception.ApiException;
import com.example.potla_vms.common.exception.AuthenticationFailedException;
import com.example.potla_vms.common.exception.BusinessRuleException;
import com.example.potla_vms.common.exception.ForbiddenOperationException;
import com.example.potla_vms.common.exception.ResourceNotFoundException;
import com.example.potla_vms.common.mail.EmailService;
import com.example.potla_vms.common.security.AuthenticatedUser;
import com.example.potla_vms.common.security.JwtService;
import com.example.potla_vms.common.security.SecurityUtils;
import com.example.potla_vms.common.util.ClientInfo;
import com.example.potla_vms.common.util.TokenUtil;

/**
 * Login / logout, OTP, forgot + reset password and change password.
 * Methods that can fail after recording a failed attempt use noRollbackFor so that failed-attempt
 * counters, OTP attempts and security events are kept even though an exception is thrown.
 */
@Service
public class AuthServiceImpl implements AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthServiceImpl.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final SessionService sessionService;
    private final JwtService jwtService;
    private final LoginHistoryService history;
    private final PasswordResetTokenRepository tokenRepository;
    private final EmailService emailService;
    private final AppProperties props;
    private final PermissionResolver permissionResolver;
    private final List<AccountAccessGuard> accessGuards;
    private final String dummyHash;

    public AuthServiceImpl(UserRepository userRepository, PasswordEncoder passwordEncoder,
                           SessionService sessionService, JwtService jwtService, LoginHistoryService history,
                           PasswordResetTokenRepository tokenRepository, EmailService emailService,
                           AppProperties props, PermissionResolver permissionResolver,
                           List<AccountAccessGuard> accessGuards) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.sessionService = sessionService;
        this.jwtService = jwtService;
        this.history = history;
        this.tokenRepository = tokenRepository;
        this.emailService = emailService;
        this.props = props;
        this.permissionResolver = permissionResolver;
        this.accessGuards = accessGuards;
        // Used to spend the same BCrypt time for unknown emails (prevents user enumeration by timing).
        this.dummyHash = passwordEncoder.encode("vms-dummy-password-for-timing");
    }

    // ------------------------------------------------------------------ login

    @Override
    @Transactional(noRollbackFor = ApiException.class)
    public LoginResponse login(LoginRequest request, ClientInfo client) {
        String email = request.email().trim().toLowerCase();
        User user = userRepository.findByEmailIgnoreCase(email).orElse(null);

        if (user == null) {
            passwordEncoder.matches(request.password(), dummyHash);
            history.record(null, email, SecurityEventType.LOGIN_FAILED, false, client, "Unknown email");
            throw new AuthenticationFailedException("INVALID_CREDENTIALS", "Invalid email or password.");
        }

        Instant now = Instant.now();
        if (user.isLocked()) {
            history.record(user, email, SecurityEventType.LOGIN_BLOCKED, false, client, "Account is locked");
            long minutes = Duration.between(now, user.getLockedUntil()).toMinutes() + 1;
            throw new ForbiddenOperationException("ACCOUNT_LOCKED",
                    "This account is temporarily locked after too many failed attempts. Try again in about "
                            + minutes + " minute(s) or contact an administrator.");
        }

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            int attempts = user.getFailedLoginAttempts() + 1;
            boolean lock = attempts >= props.lockout().maxFailedAttempts();
            if (lock) {
                user.setLockedUntil(now.plus(props.lockout().lockMinutes(), ChronoUnit.MINUTES));
                user.setFailedLoginAttempts(0);
            } else {
                user.setFailedLoginAttempts(attempts);
            }
            userRepository.save(user);
            history.record(user, email, SecurityEventType.LOGIN_FAILED, false, client, "Wrong password");
            if (lock) {
                history.record(user, email, SecurityEventType.ACCOUNT_LOCKED, false, client,
                        "Locked for " + props.lockout().lockMinutes() + " minutes after repeated failures");
            }
            throw new AuthenticationFailedException("INVALID_CREDENTIALS", "Invalid email or password.");
        }

        if (user.getStatus() != UserStatus.ACTIVE) {
            history.record(user, email, SecurityEventType.LOGIN_FAILED, false, client, "Inactive account");
            throw new ForbiddenOperationException("ACCOUNT_INACTIVE",
                    "This account is inactive. Please contact your administrator.");
        }
        assertAccountAllowed(user, email, client);

        if (props.otp().enabled()) {
            return startOtpChallenge(user, client);
        }
        return completeLogin(user, client);
    }

    private LoginResponse startOtpChallenge(User user, ClientInfo client) {
        Instant now = Instant.now();
        int expiry = props.otp().expiryMinutes();
        tokenRepository.invalidateUnused(user.getId(), TokenPurpose.LOGIN_OTP, now);

        String otp = TokenUtil.randomOtp();
        String challengeId = UUID.randomUUID().toString();
        PasswordResetToken token = new PasswordResetToken();
        token.setUser(user);
        token.setPurpose(TokenPurpose.LOGIN_OTP);
        token.setChallengeId(challengeId);
        token.setTokenHash(TokenUtil.sha256(challengeId + ":" + otp));
        token.setExpiresAt(now.plus(expiry, ChronoUnit.MINUTES));
        token.setCreatedAt(now);
        token.setRequestIp(client != null ? client.ipAddress() : null);
        tokenRepository.save(token);

        emailService.sendLoginOtp(user.getEmail(), user.getFullName(), otp, expiry);
        history.record(user, user.getEmail(), SecurityEventType.OTP_SENT, true, client, "Login verification code sent");
        return LoginResponse.otpChallenge(challengeId, maskEmail(user.getEmail()), expiry);
    }

    @Override
    @Transactional(noRollbackFor = ApiException.class)
    public LoginResponse verifyOtp(VerifyOtpRequest request, ClientInfo client) {
        if (!props.otp().enabled()) {
            throw new BusinessRuleException("OTP_DISABLED", "One-time codes are not enabled.");
        }
        PasswordResetToken token = tokenRepository
                .findByChallengeIdAndPurpose(request.challengeId(), TokenPurpose.LOGIN_OTP)
                .orElseThrow(() -> new AuthenticationFailedException("OTP_INVALID",
                        "The verification code is invalid or has expired. Please sign in again."));
        User user = token.getUser();
        Instant now = Instant.now();

        if (!token.isUsable()) {
            throw new AuthenticationFailedException("OTP_INVALID",
                    "The verification code is invalid or has expired. Please sign in again.");
        }
        if (token.getAttempts() >= props.otp().maxAttempts()) {
            token.setUsedAt(now);
            tokenRepository.save(token);
            throw new AuthenticationFailedException("OTP_ATTEMPTS_EXCEEDED",
                    "Too many incorrect codes. Please sign in again.");
        }

        String actual = TokenUtil.sha256(request.challengeId() + ":" + request.otp().trim());
        if (!TokenUtil.secureEquals(token.getTokenHash(), actual)) {
            token.setAttempts(token.getAttempts() + 1);
            if (token.getAttempts() >= props.otp().maxAttempts()) {
                token.setUsedAt(now);
            }
            tokenRepository.save(token);
            history.record(user, user.getEmail(), SecurityEventType.OTP_FAILED, false, client, "Wrong verification code");
            throw new AuthenticationFailedException("OTP_INVALID", "Incorrect verification code.");
        }

        token.setUsedAt(now);
        tokenRepository.save(token);

        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new ForbiddenOperationException("ACCOUNT_INACTIVE",
                    "This account is inactive. Please contact your administrator.");
        }
        if (user.isLocked()) {
            throw new ForbiddenOperationException("ACCOUNT_LOCKED", "This account is temporarily locked.");
        }
        assertAccountAllowed(user, user.getEmail(), client);
        return completeLogin(user, client);
    }

    /** Lets other modules block sign-in (e.g. the user's client company is suspended). */
    private void assertAccountAllowed(User user, String email, ClientInfo client) {
        for (AccountAccessGuard guard : accessGuards) {
            try {
                guard.assertCanSignIn(user);
            } catch (ApiException e) {
                history.record(user, email, SecurityEventType.LOGIN_BLOCKED, false, client, e.getErrorCode());
                throw e;
            }
        }
    }

    private LoginResponse completeLogin(User user, ClientInfo client) {
        user.setFailedLoginAttempts(0);
        user.setLockedUntil(null);
        user.setLastLoginAt(Instant.now());
        userRepository.save(user);

        UserSession session = sessionService.createSession(user, client);
        String token = jwtService.generateToken(user.getId(), session.getSessionId(), session.getExpiresAt());
        history.record(user, user.getEmail(), SecurityEventType.LOGIN_SUCCESS, true, client, session.getDeviceLabel());

        return LoginResponse.authenticated(token, session.getExpiresAt(), props.session().idleTimeoutMinutes(),
                buildProfile(user));
    }

    // ------------------------------------------------------------------ logout

    @Override
    @Transactional
    public void logout(ClientInfo client) {
        AuthenticatedUser current = SecurityUtils.requireCurrentUser();
        sessionService.revokeBySessionId(current.sessionId(), "LOGOUT");
        history.record(userRepository.getReferenceById(current.userId()), current.email(),
                SecurityEventType.LOGOUT, true, client, null);
    }

    // ------------------------------------------------------------------ forgot / reset password

    @Override
    @Transactional(noRollbackFor = ApiException.class)
    public void forgotPassword(ForgotPasswordRequest request, ClientInfo client) {
        String email = request.email().trim().toLowerCase();
        User user = userRepository.findByEmailIgnoreCase(email).orElse(null);
        if (user == null || user.getStatus() != UserStatus.ACTIVE) {
            // Same outward behaviour as for a real account: never reveal whether an email is registered.
            return;
        }
        Instant now = Instant.now();
        int expiry = props.passwordReset().expiryMinutes();
        tokenRepository.invalidateUnused(user.getId(), TokenPurpose.PASSWORD_RESET, now);

        String rawToken = TokenUtil.randomToken();
        PasswordResetToken token = new PasswordResetToken();
        token.setUser(user);
        token.setPurpose(TokenPurpose.PASSWORD_RESET);
        token.setTokenHash(TokenUtil.sha256(rawToken));
        token.setExpiresAt(now.plus(expiry, ChronoUnit.MINUTES));
        token.setCreatedAt(now);
        token.setRequestIp(client != null ? client.ipAddress() : null);
        tokenRepository.save(token);
        history.record(user, email, SecurityEventType.PASSWORD_RESET_REQUESTED, true, client, null);

        String link = props.frontendUrl() + "/reset-password?token=" + rawToken;
        try {
            emailService.sendPasswordReset(user.getEmail(), user.getFullName(), link, expiry);
        } catch (ApiException e) {
            log.warn("Password reset email could not be delivered: {}", e.getErrorCode());
        }
    }

    @Override
    @Transactional(noRollbackFor = ApiException.class)
    public void resetPassword(ResetPasswordRequest request, ClientInfo client) {
        PasswordResetToken token = tokenRepository
                .findByTokenHashAndPurpose(TokenUtil.sha256(request.token().trim()), TokenPurpose.PASSWORD_RESET)
                .filter(PasswordResetToken::isUsable)
                .orElseThrow(() -> new BusinessRuleException("INVALID_RESET_TOKEN",
                        "This password reset link is invalid or has expired. Please request a new one."));
        User user = token.getUser();
        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new ForbiddenOperationException("ACCOUNT_INACTIVE",
                    "This account is inactive. Please contact your administrator.");
        }
        token.setUsedAt(Instant.now());
        tokenRepository.save(token);

        applyNewPassword(user, request.newPassword(), false);
        user.setFailedLoginAttempts(0);
        user.setLockedUntil(null);
        userRepository.save(user);

        sessionService.revokeAllForUser(user.getId(), "PASSWORD_RESET", null);
        history.record(user, user.getEmail(), SecurityEventType.PASSWORD_RESET_COMPLETED, true, client, null);
    }

    // ------------------------------------------------------------------ change password / profile

    @Override
    @Transactional(noRollbackFor = ApiException.class)
    public void changePassword(ChangePasswordRequest request, ClientInfo client) {
        AuthenticatedUser current = SecurityUtils.requireCurrentUser();
        User user = loadUser(current.userId());

        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new BusinessRuleException("CURRENT_PASSWORD_INCORRECT", "The current password is incorrect.");
        }
        if (passwordEncoder.matches(request.newPassword(), user.getPasswordHash())) {
            throw new BusinessRuleException("PASSWORD_REUSE", "The new password must be different from the current password.");
        }
        applyNewPassword(user, request.newPassword(), false);
        userRepository.save(user);

        sessionService.revokeAllForUser(user.getId(), "PASSWORD_CHANGED", current.sessionId());
        history.record(user, user.getEmail(), SecurityEventType.PASSWORD_CHANGED, true, client,
                "Other devices were signed out");
    }

    @Override
    @Transactional(readOnly = true)
    public UserProfileResponse getProfile() {
        return buildProfile(loadUser(SecurityUtils.requireCurrentUser().userId()));
    }

    @Override
    @Transactional
    public UserProfileResponse updateProfile(UpdateProfileRequest request) {
        User user = loadUser(SecurityUtils.requireCurrentUser().userId());
        user.setFullName(request.fullName().trim());
        user.setPhone(request.phone() == null || request.phone().isBlank() ? null : request.phone().trim());
        return buildProfile(userRepository.save(user));
    }

    // ------------------------------------------------------------------ helpers

    private User loadUser(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("USER_NOT_FOUND", "User not found."));
    }

    private void applyNewPassword(User user, String rawPassword, boolean mustChange) {
        user.setPasswordHash(passwordEncoder.encode(rawPassword));
        user.setPasswordChangedAt(Instant.now());
        user.setMustChangePassword(mustChange);
    }

    private UserProfileResponse buildProfile(User user) {
        Set<String> permissions = permissionResolver.resolve(user);
        return AuthMapper.toProfile(user, permissions);
    }

    static String maskEmail(String email) {
        int at = email.indexOf('@');
        if (at <= 1) {
            return "***" + email.substring(Math.max(at, 0));
        }
        return email.charAt(0) + "***" + email.substring(at);
    }
}
