package com.example.potla_vms.auth.entity;

import java.util.Set;

/** The four system roles defined by the VMS requirements. */
public final class RoleNames {

    public static final String SUPER_ADMIN = "SUPER_ADMIN";
    public static final String ADMIN = "ADMIN";
    public static final String VENDOR = "VENDOR";
    public static final String CLIENT = "CLIENT";

    /** VMS-side (owner team) roles - users with these roles are created by Super Admin. */
    public static final Set<String> INTERNAL = Set.of(SUPER_ADMIN, ADMIN);

    private RoleNames() {
    }
}
