package com.agora.helpdesk.integration.ad;

import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;
import org.springframework.ldap.core.DirContextOperations;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.ldap.authentication.ad.ActiveDirectoryLdapAuthenticationProvider;
import org.springframework.security.ldap.userdetails.LdapUserDetails;
import org.springframework.ldap.core.ContextSource;
import org.springframework.security.ldap.SpringSecurityLdapTemplate;
import org.springframework.stereotype.Component;

/**
 * Active Directory On-Premises authenticator wrapping Spring Security's
 * {@link ActiveDirectoryLdapAuthenticationProvider}.
 */
@Component
public class ActiveDirectoryAuthenticator implements DirectoryAuthenticator {

    private final ActiveDirectoryProperties properties;
    private final ActiveDirectoryLdapAuthenticationProvider adProvider;
    private final ContextSource contextSource;

    public ActiveDirectoryAuthenticator(ActiveDirectoryProperties properties, ContextSource contextSource) {
        this.properties = properties;
        this.contextSource = contextSource;
        if (properties.enabled()) {
            ActiveDirectoryLdapAuthenticationProvider provider =
                    new ActiveDirectoryLdapAuthenticationProvider(
                            properties.domain(),
                            properties.url(),
                            properties.rootDn());
            if (properties.userSearchFilter() != null && !properties.userSearchFilter().isBlank()) {
                provider.setSearchFilter(properties.userSearchFilter());
            }
            provider.setConvertSubErrorCodesToExceptions(true);
            this.adProvider = provider;
        } else {
            this.adProvider = null;
        }
    }

    @Override
    public boolean isEnabled() {
        return properties.enabled();
    }

    @Override
    public DirectoryUserProfile authenticate(String usernameOrEmail, String rawPassword) {
        if (!properties.enabled() || adProvider == null) {
            throw new BadCredentialsException("Active Directory authentication is disabled");
        }
        Authentication auth = adProvider.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(usernameOrEmail, rawPassword));
        if (!(auth.getPrincipal() instanceof LdapUserDetails ldapUser)) {
            throw new BadCredentialsException("Unexpected AD principal type");
        }

        SpringSecurityLdapTemplate template = new SpringSecurityLdapTemplate(contextSource);
        DirContextOperations ctx = template.retrieveEntry(ldapUser.getDn(),
                new String[]{"objectGUID", "sAMAccountName", "userPrincipalName", "mail", "givenName", "sn", "memberOf"});

        String objectGuid = extractGuid(ctx.getObjectAttribute("objectGUID"), ldapUser.getDn());
        String sam = firstNonBlank(ctx.getStringAttribute("sAMAccountName"), ldapUser.getUsername());
        String upn = firstNonBlank(ctx.getStringAttribute("userPrincipalName"), usernameOrEmail);
        String mail = firstNonBlank(ctx.getStringAttribute("mail"), upn);
        String givenName = firstNonBlank(ctx.getStringAttribute("givenName"), sam);
        String sn = firstNonBlank(ctx.getStringAttribute("sn"), "");
        String[] rawGroups = ctx.getStringAttributes("memberOf");
        Set<String> groups = rawGroups == null
                ? Collections.emptySet()
                : new LinkedHashSet<>(Arrays.asList(rawGroups));

        return new DirectoryUserProfile(objectGuid, sam, upn, mail, givenName, sn, groups);
    }

    private static String extractGuid(Object rawGuid, String fallbackDn) {
        if (rawGuid instanceof byte[] bytes && bytes.length == 16) {
            ByteBuffer bb = ByteBuffer.wrap(bytes);
            return new UUID(bb.getLong(), bb.getLong()).toString();
        }
        if (rawGuid instanceof String str && !str.isBlank()) {
            return str;
        }
        return UUID.nameUUIDFromBytes(fallbackDn.getBytes()).toString();
    }

    private static String firstNonBlank(String primary, String fallback) {
        return (primary != null && !primary.isBlank()) ? primary : fallback;
    }
}
