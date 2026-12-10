package com.example.potla_vms.client.service;

import org.springframework.stereotype.Service;

import com.example.potla_vms.auth.entity.User;
import com.example.potla_vms.auth.repository.UserRepository;
import com.example.potla_vms.common.exception.ForbiddenOperationException;
import com.example.potla_vms.common.exception.ResourceNotFoundException;
import com.example.potla_vms.common.security.AuthenticatedUser;
import com.example.potla_vms.common.security.SecurityUtils;

@Service
public class ClientAccessServiceImpl implements ClientAccessService {

    private final UserRepository userRepository;

    public ClientAccessServiceImpl(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public ClientAccess forRead(String ref) {
        return resolve(ref, "CLIENT_VIEW", false);
    }

    @Override
    public ClientAccess forWrite(String ref) {
        return resolve(ref, "CLIENT_UPDATE", true);
    }

    @Override
    public ClientAccess forUsers(String ref, boolean write) {
        return resolve(ref, write ? "CLIENT_USER_MANAGE" : "CLIENT_VIEW", true);
    }

    @Override
    public Long requireNumericId(String ref) {
        try {
            return Long.valueOf(ref);
        } catch (NumberFormatException e) {
            throw new ResourceNotFoundException("CLIENT_NOT_FOUND", "Client not found.");
        }
    }

    ClientAccess resolve(String ref, String staffAuthority, boolean ownerMustBeAdmin) {
        AuthenticatedUser me = SecurityUtils.requireCurrentUser();
        User user = userRepository.findById(me.userId())
                .orElseThrow(() -> new ForbiddenOperationException("ACCESS_DENIED", "Access denied."));
        boolean clientUser = user.getClientId() != null;

        Long target;
        if ("me".equalsIgnoreCase(ref)) {
            if (!clientUser) {
                throw new ForbiddenOperationException("NOT_A_CLIENT_USER", "This account does not belong to a client company.");
            }
            target = user.getClientId();
        } else {
            target = requireNumericId(ref);
        }

        if (clientUser) {
            if (!user.getClientId().equals(target)) {
                throw new ForbiddenOperationException("ACCESS_DENIED", "You can only access your own company.");
            }
            if (ownerMustBeAdmin && !user.isClientAdmin()) {
                throw new ForbiddenOperationException("CLIENT_ADMIN_REQUIRED",
                        "Only your company administrator can do this.");
            }
            return new ClientAccess(target, false, user.getId(), user.getEmail());
        }
        if (!SecurityUtils.hasAuthority(staffAuthority)) {
            throw new ForbiddenOperationException("ACCESS_DENIED", "You do not have permission to perform this action.");
        }
        return new ClientAccess(target, true, user.getId(), user.getEmail());
    }
}
