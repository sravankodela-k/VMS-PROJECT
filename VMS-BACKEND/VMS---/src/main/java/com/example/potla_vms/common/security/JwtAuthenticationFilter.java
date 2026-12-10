package com.example.potla_vms.common.security;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.web.filter.OncePerRequestFilter;

import com.example.potla_vms.auth.entity.User;
import com.example.potla_vms.auth.entity.UserStatus;
import com.example.potla_vms.auth.repository.UserRepository;
import com.example.potla_vms.auth.service.PermissionResolver;
import com.example.potla_vms.auth.service.SessionCheckResult;
import com.example.potla_vms.auth.service.SessionService;

import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Validates "Authorization: Bearer <jwt>" on every request: signature, then the server-side session
 * (revoked / expired / idle timeout), then the user's account state. Roles and permissions are loaded
 * fresh on each request so that permission changes apply immediately.
 */
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    public static final String ERROR_ATTRIBUTE = "vms.auth.error";

    private final JwtService jwtService;
    private final SessionService sessionService;
    private final UserRepository userRepository;
    private final PermissionResolver permissionResolver;

    public JwtAuthenticationFilter(JwtService jwtService, SessionService sessionService,
                                   UserRepository userRepository, PermissionResolver permissionResolver) {
        this.jwtService = jwtService;
        this.sessionService = sessionService;
        this.userRepository = userRepository;
        this.permissionResolver = permissionResolver;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            authenticate(request, header.substring(7).trim());
        }
        chain.doFilter(request, response);
    }

    private void authenticate(HttpServletRequest request, String token) {
        try {
            JwtService.TokenClaims claims = jwtService.parse(token);

            SessionCheckResult check = sessionService.checkAndTouch(claims.sessionId(), claims.userId());
            if (check != SessionCheckResult.VALID) {
                request.setAttribute(ERROR_ATTRIBUTE,
                        check == SessionCheckResult.REVOKED ? "SESSION_REVOKED" : "SESSION_EXPIRED");
                return;
            }

            Optional<User> found = userRepository.findById(claims.userId());
            if (found.isEmpty() || found.get().getStatus() != UserStatus.ACTIVE) {
                request.setAttribute(ERROR_ATTRIBUTE, "ACCOUNT_INACTIVE");
                return;
            }
            User user = found.get();

            Set<String> permissions = permissionResolver.resolve(user);
            List<GrantedAuthority> authorities = new ArrayList<>();
            authorities.add(new SimpleGrantedAuthority("ROLE_" + user.getRole().getName()));
            permissions.forEach(p -> authorities.add(new SimpleGrantedAuthority(p)));

            AuthenticatedUser principal = new AuthenticatedUser(user.getId(), user.getEmail(), user.getFullName(),
                    user.getRole().getName(), claims.sessionId());
            UsernamePasswordAuthenticationToken authentication =
                    new UsernamePasswordAuthenticationToken(principal, null, authorities);
            authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
            SecurityContextHolder.getContext().setAuthentication(authentication);
        } catch (JwtException | IllegalArgumentException e) {
            request.setAttribute(ERROR_ATTRIBUTE, "TOKEN_INVALID");
        }
    }
}
