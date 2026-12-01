package com.agora.helpdesk.integration.ad;

import java.util.Map;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "agora.security.ad")
public record ActiveDirectoryProperties(
        boolean enabled,
        String domain,
        String url,
        String rootDn,
        String userSearchFilter,
        Map<String, String> groupRoleMapping
) {
}
