package com.agora.helpdesk.integration.exchange;

public record MailMessageCommand(
        String to,
        String subject,
        String textBody,
        String correlationId
) {
}
