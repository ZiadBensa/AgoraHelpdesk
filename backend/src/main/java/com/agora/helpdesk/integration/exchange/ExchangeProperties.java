package com.agora.helpdesk.integration.exchange;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "agora.integration.exchange")
public record ExchangeProperties(
        boolean enabled,
        String fromAddress,
        String ewsUrl
) {
}
