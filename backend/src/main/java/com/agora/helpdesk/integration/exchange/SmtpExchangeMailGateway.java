package com.agora.helpdesk.integration.exchange;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

/**
 * On-Premises Exchange SMTP connector. When {@code agora.integration.exchange.enabled=false}
 * (local development), messages are logged without attempting a network connection.
 */
@Component
public class SmtpExchangeMailGateway implements ExchangeMailGateway {

    private static final Logger log = LoggerFactory.getLogger(SmtpExchangeMailGateway.class);

    private final ExchangeProperties properties;
    private final JavaMailSender mailSender;

    public SmtpExchangeMailGateway(ExchangeProperties properties, JavaMailSender mailSender) {
        this.properties = properties;
        this.mailSender = mailSender;
    }

    @Override
    public boolean isEnabled() {
        return properties.enabled();
    }

    @Override
    public void send(MailMessageCommand command) {
        if (!properties.enabled()) {
            log.debug("[Exchange disabled] Skipping mail to={} subject='{}' correlationId={}",
                    command.to(), command.subject(), command.correlationId());
            return;
        }
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(properties.fromAddress());
        message.setTo(command.to());
        message.setSubject(command.subject());
        message.setText(command.textBody());
        mailSender.send(message);
    }
}
