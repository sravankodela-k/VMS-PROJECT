package com.example.potla_vms.auth.bootstrap;

import java.time.Instant;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import com.example.potla_vms.auth.dto.PasswordRules;
import com.example.potla_vms.auth.entity.Role;
import com.example.potla_vms.auth.entity.RoleNames;
import com.example.potla_vms.auth.entity.User;
import com.example.potla_vms.auth.entity.UserStatus;
import com.example.potla_vms.auth.repository.RoleRepository;
import com.example.potla_vms.auth.repository.UserRepository;
import com.example.potla_vms.common.config.AppProperties;

/**
 * Creates the very first Super Admin when none exists. The password is read from configuration
 * (VMS_SUPERADMIN_PASSWORD) and is never hard-coded or logged.
 */
@Component
public class SuperAdminInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(SuperAdminInitializer.class);

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final AppProperties props;

    public SuperAdminInitializer(UserRepository userRepository, RoleRepository roleRepository,
                                 PasswordEncoder passwordEncoder, AppProperties props) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.props = props;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (userRepository.existsByRole_Name(RoleNames.SUPER_ADMIN)) {
            return;
        }
        String password = props.bootstrap().superAdminPassword();
        if (password == null || password.isBlank()) {
            log.warn("No Super Admin exists yet. Set the VMS_SUPERADMIN_PASSWORD environment variable "
                    + "(and optionally VMS_SUPERADMIN_EMAIL) and restart to create the first Super Admin.");
            return;
        }
        if (!password.matches(PasswordRules.REGEX)) {
            throw new IllegalStateException("VMS_SUPERADMIN_PASSWORD does not meet the password policy: "
                    + PasswordRules.MESSAGE);
        }
        String email = props.bootstrap().superAdminEmail().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new IllegalStateException("Cannot create the first Super Admin: a user with email " + email
                    + " already exists with a different role.");
        }
        Role role = roleRepository.findByName(RoleNames.SUPER_ADMIN)
                .orElseThrow(() -> new IllegalStateException("SUPER_ADMIN role is missing; check Flyway migrations"));

        User user = new User();
        user.setEmail(email);
        user.setFullName(props.bootstrap().superAdminName());
        user.setRole(role);
        user.setStatus(UserStatus.ACTIVE);
        user.setPasswordHash(passwordEncoder.encode(password));
        user.setPasswordChangedAt(Instant.now());
        user.setMustChangePassword(false);
        userRepository.save(user);
        log.info("Created the first Super Admin account: {}", email);
    }
}
