package com.example.potla_vms.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.example.potla_vms.auth.dto.ForgotPasswordRequest;
import com.example.potla_vms.auth.dto.LoginRequest;
import com.example.potla_vms.auth.dto.LoginResponse;
import com.example.potla_vms.auth.dto.ResetPasswordRequest;
import com.example.potla_vms.auth.dto.VerifyOtpRequest;
import com.example.potla_vms.auth.entity.PasswordResetToken;
import com.example.potla_vms.auth.entity.Role;
import com.example.potla_vms.auth.entity.RoleNames;
import com.example.potla_vms.auth.entity.SecurityEventType;
import com.example.potla_vms.auth.entity.TokenPurpose;
import com.example.potla_vms.auth.entity.User;
import com.example.potla_vms.auth.entity.UserSession;
import com.example.potla_vms.auth.entity.UserStatus;
import com.example.potla_vms.auth.repository.PasswordResetTokenRepository;
import com.example.potla_vms.auth.repository.UserRepository;
import com.example.potla_vms.auth.service.LoginHistoryService;
import com.example.potla_vms.auth.service.PermissionResolver;
import com.example.potla_vms.auth.service.SessionService;
import com.example.potla_vms.auth.service.impl.AuthServiceImpl;
import com.example.potla_vms.common.config.AppProperties;
import com.example.potla_vms.common.exception.AuthenticationFailedException;
import com.example.potla_vms.common.exception.BusinessRuleException;
import com.example.potla_vms.common.exception.ForbiddenOperationException;
import com.example.potla_vms.common.mail.EmailService;
import com.example.potla_vms.common.security.JwtService;
import com.example.potla_vms.common.util.ClientInfo;
import com.example.potla_vms.common.util.TokenUtil;
import com.example.potla_vms.support.TestFixtures;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AuthServiceImplTest {

    private static final String PASSWORD = "Str0ng!Pass";
    private static final ClientInfo CLIENT = new ClientInfo("127.0.0.1", "JUnit");

    @Mock UserRepository userRepository;
    @Mock SessionService sessionService;
    @Mock JwtService jwtService;
    @Mock LoginHistoryService history;
    @Mock PasswordResetTokenRepository tokenRepository;
    @Mock EmailService emailService;
    @Mock PermissionResolver permissionResolver;

    private final PasswordEncoder encoder = new BCryptPasswordEncoder(4);
    private User user;

    private AuthServiceImpl service(AppProperties props) {
        return new AuthServiceImpl(userRepository, encoder, sessionService, jwtService, history, tokenRepository,
                emailService, props, permissionResolver, List.of());
    }

    @BeforeEach
    void setUp() {
        Role admin = TestFixtures.role(2, RoleNames.ADMIN, true);
        user = TestFixtures.user(10, "admin@vms.test", admin, encoder.encode(PASSWORD));
        when(userRepository.findByEmailIgnoreCase("admin@vms.test")).thenReturn(Optional.of(user));
        when(permissionResolver.resolve(any())).thenReturn(Set.of("USER_VIEW"));
        when(tokenRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        UserSession session = new UserSession();
        session.setSessionId("sess-1");
        session.setDeviceLabel("Chrome on Windows");
        session.setExpiresAt(Instant.now().plus(8, ChronoUnit.HOURS));
        when(sessionService.createSession(any(), any())).thenReturn(session);
        when(jwtService.generateToken(any(), anyString(), any())).thenReturn("jwt-token");
    }

    @Test
    void successfulLoginReturnsTokenProfileAndRecordsEvent() {
        user.setFailedLoginAttempts(2);
        LoginResponse res = service(TestFixtures.props()).login(new LoginRequest(" Admin@VMS.test ", PASSWORD), CLIENT);

        assertFalse(res.otpRequired());
        assertEquals("jwt-token", res.accessToken());
        assertEquals("Bearer", res.tokenType());
        assertEquals("ADMIN", res.user().role());
        assertTrue(res.user().permissions().contains("USER_VIEW"));
        assertEquals(0, user.getFailedLoginAttempts());
        assertNotNull(user.getLastLoginAt());
        verify(history).record(eq(user), anyString(), eq(SecurityEventType.LOGIN_SUCCESS), eq(true), any(), any());
    }

    @Test
    void unknownEmailIsRejectedWithGenericMessageAndLogged() {
        AuthenticationFailedException ex = assertThrows(AuthenticationFailedException.class,
                () -> service(TestFixtures.props()).login(new LoginRequest("nobody@vms.test", PASSWORD), CLIENT));
        assertEquals("INVALID_CREDENTIALS", ex.getErrorCode());
        verify(history).record(eq(null), eq("nobody@vms.test"), eq(SecurityEventType.LOGIN_FAILED), eq(false), any(), any());
    }

    @Test
    void wrongPasswordCountsAttemptsAndLocksAccountAtThreshold() {
        AuthServiceImpl service = service(TestFixtures.props(false, 3, 10));
        for (int i = 0; i < 2; i++) {
            assertThrows(AuthenticationFailedException.class, () -> service.login(new LoginRequest("admin@vms.test", "Wrong!Pass1"), CLIENT));
        }
        assertEquals(2, user.getFailedLoginAttempts());
        assertNull(user.getLockedUntil());

        assertThrows(AuthenticationFailedException.class, () -> service.login(new LoginRequest("admin@vms.test", "Wrong!Pass1"), CLIENT));
        assertNotNull(user.getLockedUntil());
        assertTrue(user.isLocked());
        verify(history).record(eq(user), anyString(), eq(SecurityEventType.ACCOUNT_LOCKED), eq(false), any(), any());

        // even the correct password is refused while locked
        ForbiddenOperationException locked = assertThrows(ForbiddenOperationException.class,
                () -> service.login(new LoginRequest("admin@vms.test", PASSWORD), CLIENT));
        assertEquals("ACCOUNT_LOCKED", locked.getErrorCode());
    }

    @Test
    void inactiveAccountCannotLogIn() {
        user.setStatus(UserStatus.INACTIVE);
        ForbiddenOperationException ex = assertThrows(ForbiddenOperationException.class,
                () -> service(TestFixtures.props()).login(new LoginRequest("admin@vms.test", PASSWORD), CLIENT));
        assertEquals("ACCOUNT_INACTIVE", ex.getErrorCode());
        verify(sessionService, never()).createSession(any(), any());
    }

    @Test
    void otpFlowSendsCodeThenVerifiesIt() {
        AuthServiceImpl service = service(TestFixtures.props(true, 5, 10));
        LoginResponse challenge = service.login(new LoginRequest("admin@vms.test", PASSWORD), CLIENT);

        assertTrue(challenge.otpRequired());
        assertNull(challenge.accessToken());
        assertEquals("a***@vms.test", challenge.maskedEmail());
        verify(sessionService, never()).createSession(any(), any());

        ArgumentCaptor<String> otp = ArgumentCaptor.forClass(String.class);
        verify(emailService).sendLoginOtp(eq("admin@vms.test"), anyString(), otp.capture(), anyInt());
        ArgumentCaptor<PasswordResetToken> saved = ArgumentCaptor.forClass(PasswordResetToken.class);
        verify(tokenRepository).save(saved.capture());
        PasswordResetToken token = saved.getValue();
        assertEquals(TokenPurpose.LOGIN_OTP, token.getPurpose());
        assertFalse(token.getTokenHash().contains(otp.getValue()), "OTP must not be stored in clear text");
        when(tokenRepository.findByChallengeIdAndPurpose(challenge.challengeId(), TokenPurpose.LOGIN_OTP))
                .thenReturn(Optional.of(token));

        // wrong code -> rejected, attempt counted
        AuthenticationFailedException bad = assertThrows(AuthenticationFailedException.class,
                () -> service.verifyOtp(new VerifyOtpRequest(challenge.challengeId(), "000000".equals(otp.getValue()) ? "111111" : "000000"), CLIENT));
        assertEquals("OTP_INVALID", bad.getErrorCode());
        assertEquals(1, token.getAttempts());

        // correct code -> logged in, code cannot be reused
        LoginResponse done = service.verifyOtp(new VerifyOtpRequest(challenge.challengeId(), otp.getValue()), CLIENT);
        assertFalse(done.otpRequired());
        assertEquals("jwt-token", done.accessToken());
        assertNotNull(token.getUsedAt());
        assertThrows(AuthenticationFailedException.class,
                () -> service.verifyOtp(new VerifyOtpRequest(challenge.challengeId(), otp.getValue()), CLIENT));
    }

    @Test
    void otpIsBlockedAfterTooManyWrongAttempts() {
        AuthServiceImpl service = service(TestFixtures.props(true, 5, 10));
        LoginResponse challenge = service.login(new LoginRequest("admin@vms.test", PASSWORD), CLIENT);
        ArgumentCaptor<PasswordResetToken> saved = ArgumentCaptor.forClass(PasswordResetToken.class);
        verify(tokenRepository).save(saved.capture());
        PasswordResetToken token = saved.getValue();
        when(tokenRepository.findByChallengeIdAndPurpose(challenge.challengeId(), TokenPurpose.LOGIN_OTP))
                .thenReturn(Optional.of(token));

        for (int i = 0; i < 3; i++) { // props(): otp.maxAttempts = 3
            assertThrows(AuthenticationFailedException.class,
                    () -> service.verifyOtp(new VerifyOtpRequest(challenge.challengeId(), "123456"), CLIENT));
        }
        assertNotNull(token.getUsedAt(), "challenge must be burnt after max attempts");
    }

    @Test
    void forgotPasswordForUnknownEmailRevealsNothingAndSendsNothing() {
        service(TestFixtures.props()).forgotPassword(new ForgotPasswordRequest("ghost@vms.test"), CLIENT);
        verify(emailService, never()).sendPasswordReset(anyString(), anyString(), anyString(), anyInt());
    }

    @Test
    void forgotPasswordStoresOnlyAHashAndEmailsTheLink() {
        service(TestFixtures.props()).forgotPassword(new ForgotPasswordRequest("admin@vms.test"), CLIENT);

        ArgumentCaptor<String> link = ArgumentCaptor.forClass(String.class);
        verify(emailService).sendPasswordReset(eq("admin@vms.test"), anyString(), link.capture(), anyInt());
        String raw = link.getValue().substring(link.getValue().indexOf("token=") + 6);
        ArgumentCaptor<PasswordResetToken> saved = ArgumentCaptor.forClass(PasswordResetToken.class);
        verify(tokenRepository).save(saved.capture());
        assertEquals(TokenUtil.sha256(raw), saved.getValue().getTokenHash());
        assertTrue(link.getValue().startsWith("http://localhost:3000/reset-password?token="));
    }

    @Test
    void resetPasswordWithUnknownOrUsedTokenFails() {
        when(tokenRepository.findByTokenHashAndPurpose(anyString(), eq(TokenPurpose.PASSWORD_RESET))).thenReturn(Optional.empty());
        BusinessRuleException ex = assertThrows(BusinessRuleException.class,
                () -> service(TestFixtures.props()).resetPassword(new ResetPasswordRequest("nope", "N3w!Passw0rd"), CLIENT));
        assertEquals("INVALID_RESET_TOKEN", ex.getErrorCode());

        PasswordResetToken used = new PasswordResetToken();
        used.setUser(user);
        used.setExpiresAt(Instant.now().plus(10, ChronoUnit.MINUTES));
        used.setUsedAt(Instant.now());
        when(tokenRepository.findByTokenHashAndPurpose(eq(TokenUtil.sha256("used")), eq(TokenPurpose.PASSWORD_RESET)))
                .thenReturn(Optional.of(used));
        assertThrows(BusinessRuleException.class,
                () -> service(TestFixtures.props()).resetPassword(new ResetPasswordRequest("used", "N3w!Passw0rd"), CLIENT));
    }

    @Test
    void resetPasswordChangesPasswordUnlocksAndSignsOutEverywhere() {
        PasswordResetToken token = new PasswordResetToken();
        token.setUser(user);
        token.setExpiresAt(Instant.now().plus(10, ChronoUnit.MINUTES));
        when(tokenRepository.findByTokenHashAndPurpose(eq(TokenUtil.sha256("good-token")), eq(TokenPurpose.PASSWORD_RESET)))
                .thenReturn(Optional.of(token));
        user.setLockedUntil(Instant.now().plus(5, ChronoUnit.MINUTES));
        user.setFailedLoginAttempts(4);

        service(TestFixtures.props()).resetPassword(new ResetPasswordRequest("good-token", "N3w!Passw0rd"), CLIENT);

        assertTrue(encoder.matches("N3w!Passw0rd", user.getPasswordHash()));
        assertFalse(user.isLocked());
        assertEquals(0, user.getFailedLoginAttempts());
        assertNotNull(token.getUsedAt());
        verify(sessionService).revokeAllForUser(eq(user.getId()), eq("PASSWORD_RESET"), eq(null));
        verify(history).record(eq(user), anyString(), eq(SecurityEventType.PASSWORD_RESET_COMPLETED), anyBoolean(), any(), any());
    }
}
