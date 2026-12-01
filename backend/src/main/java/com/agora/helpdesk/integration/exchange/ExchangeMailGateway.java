package com.agora.helpdesk.integration.exchange;

/**
 * Port for outbound and inbound Microsoft Exchange On-Premises communication.
 */
public interface ExchangeMailGateway {

    boolean isEnabled();

    void send(MailMessageCommand command);
}
