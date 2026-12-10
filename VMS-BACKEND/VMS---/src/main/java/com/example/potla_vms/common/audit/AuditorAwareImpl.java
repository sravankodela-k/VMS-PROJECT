package com.example.potla_vms.common.audit;

import java.util.Optional;

import org.springframework.data.domain.AuditorAware;

import com.example.potla_vms.common.security.AuthenticatedUser;
import com.example.potla_vms.common.security.SecurityUtils;

/** Supplies the id of the signed-in user for created_by / updated_by. */
public class AuditorAwareImpl implements AuditorAware<Long> {

    @Override
    public Optional<Long> getCurrentAuditor() {
        return SecurityUtils.currentUser().map(AuthenticatedUser::userId);
    }
}
