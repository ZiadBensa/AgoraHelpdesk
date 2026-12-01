package com.agora.helpdesk.notification;

import com.agora.helpdesk.integration.exchange.ExchangeMailGateway;
import com.agora.helpdesk.integration.exchange.MailMessageCommand;
import com.agora.helpdesk.ticket.Ticket;
import com.agora.helpdesk.user.AppUser;
import com.agora.helpdesk.user.AppUserRepository;
import com.agora.helpdesk.user.Role;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InternalNotificationService {

    private final SmtpSettingsRepository smtpRepo;
    private final MailOutboxRepository outboxRepo;
    private final AppUserRepository userRepo;
    private final ExchangeMailGateway legacyGateway;

    public InternalNotificationService(
            SmtpSettingsRepository smtpRepo,
            MailOutboxRepository outboxRepo,
            AppUserRepository userRepo,
            ExchangeMailGateway legacyGateway) {
        this.smtpRepo = smtpRepo;
        this.outboxRepo = outboxRepo;
        this.userRepo = userRepo;
        this.legacyGateway = legacyGateway;
    }

    @Transactional
    public SmtpSettings currentSettings() {
        return smtpRepo.findById(1).orElseGet(() -> smtpRepo.save(new SmtpSettings()));
    }

    @Transactional
    public void notifyDispatchersNewTicket(Ticket ticket) {
        List<AppUser> cadrants = userRepo.findActiveByRole(Role.DISPATCHER);
        String subject = "[Agora Helpdesk Lab] Nouveau ticket " + ticket.getReference() + " (" + ticket.getPriority() + ")";
        String body = "Nouveau ticket client recu dans Agora Helpdesk.\n"
                + "Reference : " + ticket.getReference() + "\n"
                + "Societe   : " + ticket.getClientOrg().getName() + "\n"
                + "Titre     : " + ticket.getTitle() + "\n"
                + "Priorite  : " + ticket.getPriority();
        for (AppUser cadrant : cadrants) {
            enqueue(ticket.getId(), "TICKET_CREATED_DISPATCHER", cadrant.getEmail(), subject, body);
        }
    }

    @Transactional
    public void notifyAssignedTechnician(Ticket ticket, AppUser assignee, AppUser actor) {
        String subject = "[Agora Helpdesk Lab] Ticket assigne : " + ticket.getReference();
        String body = "Bonjour " + assignee.getFullName() + ",\n\n"
                + "Le ticket " + ticket.getReference() + " (" + ticket.getTitle() + ") vous a ete affecte par "
                + actor.getFullName() + ".\n"
                + "Client : " + ticket.getClientOrg().getName() + "\n"
                + "Priorite : " + ticket.getPriority();
        enqueue(ticket.getId(), "TICKET_ASSIGNED_TECH", assignee.getEmail(), subject, body);
    }

    @Transactional
    public MailOutbox enqueueTestMail(String targetEmail) {
        return enqueue(
                null,
                "SMTP_LAB_TEST",
                targetEmail,
                "[Agora Helpdesk Lab] Test configuration SMTP",
                "Message de verification emis par le panneau Super Admin Agora Helpdesk.");
    }

    private MailOutbox enqueue(UUID ticketId, String type, String recipient, String subject, String body) {
        MailOutbox item = new MailOutbox();
        item.setTicketId(ticketId);
        item.setEventType(type);
        item.setRecipientEmail(recipient);
        item.setSubject(subject);
        item.setBody(body);
        item.setStatus(OutboxStatus.PENDING);
        return outboxRepo.save(item);
    }

    @Scheduled(fixedDelay = 10000L)
    @Transactional
    public void flushPendingOutbox() {
        SmtpSettings cfg = currentSettings();
        if (!cfg.isEnabled()) {
            return;
        }
        List<MailOutbox> items = outboxRepo.findTop50ByStatusOrderByCreatedAtAsc(OutboxStatus.PENDING);
        for (MailOutbox item : items) {
            deliverSingle(cfg, item);
        }
    }

    @Transactional
    public void deliverSingle(SmtpSettings cfg, MailOutbox item) {
        item.setAttempts(item.getAttempts() + 1);
        try {
            if (legacyGateway.isEnabled()) {
                legacyGateway.send(new MailMessageCommand(
                        item.getRecipientEmail(), item.getSubject(), item.getBody(), String.valueOf(item.getId())));
            } else {
                JavaMailSenderImpl sender = new JavaMailSenderImpl();
                sender.setHost(cfg.getHost());
                sender.setPort(cfg.getPort());
                if (cfg.getUsername() != null && !cfg.getUsername().isBlank()) {
                    sender.setUsername(cfg.getUsername());
                    sender.setPassword(cfg.getPasswordSecret());
                }
                sender.getJavaMailProperties().put("mail.smtp.starttls.enable", String.valueOf(cfg.isStarttlsEnabled()));
                sender.getJavaMailProperties().put("mail.smtp.ssl.enable", String.valueOf(cfg.isSslEnabled()));
                SimpleMailMessage msg = new SimpleMailMessage();
                msg.setFrom(cfg.getFromAddress());
                msg.setTo(item.getRecipientEmail());
                msg.setSubject(item.getSubject());
                msg.setText(item.getBody());
                sender.send(msg);
            }
            item.setStatus(OutboxStatus.SENT);
            item.setSentAt(Instant.now());
            item.setLastError(null);
        } catch (Exception ex) {
            item.setStatus(OutboxStatus.FAILED);
            item.setLastError(ex.getMessage());
        }
    }
}
