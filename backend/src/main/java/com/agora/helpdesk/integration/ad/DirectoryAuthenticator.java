package com.agora.helpdesk.integration.ad;

/**
 * Port for authenticating internal users (technicians, dispatchers, coordinator, directors)
 * against On-Premises Windows Active Directory via LDAPS.
 */
public interface DirectoryAuthenticator {

    boolean isEnabled();

    DirectoryUserProfile authenticate(String usernameOrEmail, String rawPassword);
}
