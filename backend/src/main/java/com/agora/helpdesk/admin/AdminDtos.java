package com.agora.helpdesk.admin;

import com.agora.helpdesk.notification.MailOutbox;
import com.agora.helpdesk.notification.OutboxStatus;
import com.agora.helpdesk.notification.SmtpSettings;
import com.agora.helpdesk.user.AppUser;
import com.agora.helpdesk.user.ClientOrg;
import com.agora.helpdesk.user.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public final class AdminDtos {

    private AdminDtos() {}

    public record ClientOrgDto(
            UUID id,
            String code,
            String name,
            String contactEmail,
            String phone,
            boolean active
    ) {
        public static ClientOrgDto from(ClientOrg org) {
            return new ClientOrgDto(org.getId(), org.getCode(), org.getName(), org.getContactEmail(), org.getPhone(), org.isActive());
        }
    }

    public record CreateClientOrgRequest(
            @NotBlank String code,
            @NotBlank String name,
            String contactEmail,
            String phone
    ) {}

    public record CreateClientUserRequest(
            @NotBlank @Email String email,
            @NotBlank String firstName,
            @NotBlank String lastName,
            String phone,
            @NotNull UUID clientOrgId,
            @NotBlank String password
    ) {}

    public record CreateCollaboratorRequest(
            @NotBlank @Email String email,
            @NotBlank String firstName,
            @NotBlank String lastName,
            String phone,
            @NotEmpty Set<Role> roles,
            @NotBlank String password
    ) {}

    public record UpdateUserStatusRequest(
            boolean active,
            Set<Role> roles
    ) {}

    public record UserAccountDto(
            UUID id,
            String email,
            String firstName,
            String lastName,
            String fullName,
            String phone,
            boolean active,
            Set<Role> roles,
            UUID clientOrgId,
            String clientOrgName,
            Instant lastLoginAt
    ) {
        public static UserAccountDto from(AppUser u) {
            return new UserAccountDto(
                    u.getId(),
                    u.getEmail(),
                    u.getFirstName(),
                    u.getLastName(),
                    u.getFullName(),
                    u.getPhone(),
                    u.isActive(),
                    u.getRoles(),
                    u.getClientOrg() != null ? u.getClientOrg().getId() : null,
                    u.getClientOrg() != null ? u.getClientOrg().getName() : null,
                    u.getLastLoginAt()
            );
        }
    }

    public record SmtpConfigDto(
            boolean enabled,
            String host,
            int port,
            String username,
            boolean hasPassword,
            String fromAddress,
            String fromName,
            boolean starttlsEnabled,
            boolean sslEnabled,
            Instant updatedAt
    ) {
        public static SmtpConfigDto from(SmtpSettings s) {
            return new SmtpConfigDto(
                    s.isEnabled(),
                    s.getHost(),
                    s.getPort(),
                    s.getUsername(),
                    s.getPasswordSecret() != null && !s.getPasswordSecret().isBlank(),
                    s.getFromAddress(),
                    s.getFromName(),
                    s.isStarttlsEnabled(),
                    s.isSslEnabled(),
                    s.getUpdatedAt()
            );
        }
    }

    public record UpdateSmtpConfigRequest(
            boolean enabled,
            @NotBlank String host,
            int port,
            String username,
            String password,
            @NotBlank String fromAddress,
            @NotBlank String fromName,
            boolean starttlsEnabled,
            boolean sslEnabled
    ) {}

    public record SmtpTestRequest(
            @NotBlank @Email String recipientEmail
    ) {}

    public record MailOutboxDto(
            Long id,
            UUID ticketId,
            String eventType,
            String recipientEmail,
            String subject,
            OutboxStatus status,
            int attempts,
            String lastError,
            Instant createdAt,
            Instant sentAt
    ) {
        public static MailOutboxDto from(MailOutbox m) {
            return new MailOutboxDto(
                    m.getId(),
                    m.getTicketId(),
                    m.getEventType(),
                    m.getRecipientEmail(),
                    m.getSubject(),
                    m.getStatus(),
                    m.getAttempts(),
                    m.getLastError(),
                    m.getCreatedAt(),
                    m.getSentAt()
            );
        }
    }

    public record PendingConfigPlaceholderDto(
            String key,
            String title,
            String statusLabel,
            List<String> plannedTopics
    ) {}
}
