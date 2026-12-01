package com.agora.helpdesk.integration.ad;

/**
 * Identity source for an application user:
 * - LOCAL: External client account authenticated against PostgreSQL password_hash.
 * - AD_LDAP: Internal staff/technician authenticated against On-Premises Active Directory (LDAPS).
 */
public enum AuthProviderType {
    LOCAL,
    AD_LDAP
}
