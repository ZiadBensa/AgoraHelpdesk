package com.agora.helpdesk.ticket;

import com.agora.helpdesk.intervention.Intervention;
import com.agora.helpdesk.intervention.InterventionStatus;
import com.agora.helpdesk.intervention.WorkSession;
import com.agora.helpdesk.user.AppUser;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class TicketDtos {

    private TicketDtos() {}

    public record UserLiteDto(UUID id, String fullName, String email) {
        public static UserLiteDto from(AppUser u) {
            return u == null ? null : new UserLiteDto(u.getId(), u.getFullName(), u.getEmail());
        }
    }

    public record CategoryDto(Integer id, String code, String label) {
        public static CategoryDto from(Category c) {
            return new CategoryDto(c.getId(), c.getCode(), c.getLabel());
        }
    }

    public record TicketCreateRequest(
            @NotBlank @Size(max = 160) String title,
            @NotBlank @Size(max = 5000) String description,
            @NotNull Integer categoryId,
            @NotNull Priority priority
    ) {}

    public record AssignmentRequest(
            @NotNull UUID technicianId,
            Long version
    ) {}

    public record CommentCreateRequest(
            @NotBlank String content,
            boolean internal
    ) {}

    public record TicketSummaryDto(
            UUID id,
            String reference,
            String title,
            TicketStatus status,
            Priority priority,
            String categoryLabel,
            UUID clientOrgId,
            String clientOrgName,
            UserLiteDto requester,
            UserLiteDto assignee,
            Instant createdAt,
            Instant assignedAt,
            Instant resolvedAt,
            Long version
    ) {
        public static TicketSummaryDto from(Ticket t) {
            return new TicketSummaryDto(
                    t.getId(),
                    t.getReference(),
                    t.getTitle(),
                    t.getStatus(),
                    t.getPriority(),
                    t.getCategory().getLabel(),
                    t.getClientOrg().getId(),
                    t.getClientOrg().getName(),
                    UserLiteDto.from(t.getRequester()),
                    UserLiteDto.from(t.getAssignee()),
                    t.getCreatedAt(),
                    t.getAssignedAt(),
                    t.getResolvedAt(),
                    t.getVersion()
            );
        }
    }

    public record TicketEventDto(
            Long id,
            String eventType,
            TicketStatus fromStatus,
            TicketStatus toStatus,
            String note,
            UserLiteDto actor,
            Instant occurredAt
    ) {
        public static TicketEventDto from(TicketEvent e) {
            return new TicketEventDto(
                    e.getId(),
                    e.getEventType(),
                    e.getFromStatus(),
                    e.getToStatus(),
                    e.getNote(),
                    UserLiteDto.from(e.getActor()),
                    e.getOccurredAt()
            );
        }
    }

    public record CommentDto(
            UUID id,
            UserLiteDto author,
            String content,
            boolean internal,
            Instant createdAt
    ) {
        public static CommentDto from(TicketComment c) {
            return new CommentDto(
                    c.getId(),
                    UserLiteDto.from(c.getAuthor()),
                    c.getContent(),
                    c.isInternal(),
                    c.getCreatedAt()
            );
        }
    }

    public record WorkSessionDto(Long id, Instant startedAt, Instant endedAt) {
        public static WorkSessionDto from(WorkSession s) {
            return new WorkSessionDto(s.getId(), s.getStartedAt(), s.getEndedAt());
        }
    }

    public record InterventionDto(
            UUID id,
            UUID ticketId,
            UserLiteDto technician,
            InterventionStatus status,
            Instant startedAt,
            Instant endedAt,
            Integer effectiveMinutes,
            String summary,
            String detailsJson,
            List<WorkSessionDto> sessions
    ) {
        public static InterventionDto from(Intervention i) {
            return new InterventionDto(
                    i.getId(),
                    i.getTicket().getId(),
                    UserLiteDto.from(i.getTechnician()),
                    i.getStatus(),
                    i.getStartedAt(),
                    i.getEndedAt(),
                    i.getEffectiveMinutes(),
                    i.getSummary(),
                    i.getDetailsJson(),
                    i.getSessions().stream().map(WorkSessionDto::from).toList()
            );
        }
    }

    public record TicketDetailDto(
            UUID id,
            String reference,
            String title,
            String description,
            TicketStatus status,
            Priority priority,
            CategoryDto category,
            UUID clientOrgId,
            String clientOrgName,
            UserLiteDto requester,
            UserLiteDto assignee,
            Instant createdAt,
            Instant assignedAt,
            Instant resolvedAt,
            Long version,
            List<TicketEventDto> events,
            List<CommentDto> comments,
            List<InterventionDto> interventions
    ) {}

    public record TechnicianWorkloadDto(
            UUID id,
            String fullName,
            String email,
            boolean isDispatcher,
            long activeAssignedCount
    ) {}
}
