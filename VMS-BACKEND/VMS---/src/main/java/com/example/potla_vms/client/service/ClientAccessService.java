package com.example.potla_vms.client.service;

public interface ClientAccessService {

    /** Read access: staff with CLIENT_VIEW, or any user of that client. {@code ref} is a client id or "me". */
    ClientAccess forRead(String ref);

    /** Write access: staff with CLIENT_UPDATE, or the company administrator of that client. */
    ClientAccess forWrite(String ref);

    /** User management: staff with CLIENT_USER_MANAGE (CLIENT_VIEW to read), or the company administrator. */
    ClientAccess forUsers(String ref, boolean write);

    /** For staff-only endpoints that require a numeric client id. */
    Long requireNumericId(String ref);
}
