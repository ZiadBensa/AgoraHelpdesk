package com.agora.helpdesk.integration.ad;

import java.util.Set;

/**
 * Normalized profile returned by On-Premises Active Directory after a successful LDAPS bind.
 * objectGuid is the immutable AD identifier stored in app_user.ad_object_guid.
 */
public record DirectoryUserProfile(
        String objectGuid,
        String samAccountName,
        String userPrincipalName,
        String email,
        String firstName,
        String lastName,
        Set<String> memberOfDns
) {
}
