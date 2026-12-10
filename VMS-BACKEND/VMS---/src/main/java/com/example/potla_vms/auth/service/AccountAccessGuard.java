package com.example.potla_vms.auth.service;

import com.example.potla_vms.auth.entity.User;

/**
 * Extension point: other modules (client, vendor) can refuse sign-in for users of an organization that is,
 * for example, suspended. Implementations throw an ApiException (e.g. ForbiddenOperationException).
 */
public interface AccountAccessGuard {

    void assertCanSignIn(User user);
}
