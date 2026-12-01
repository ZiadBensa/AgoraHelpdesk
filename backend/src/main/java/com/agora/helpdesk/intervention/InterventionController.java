package com.agora.helpdesk.intervention;

import com.agora.helpdesk.auth.AgoraTokenCodec;
import com.agora.helpdesk.common.ApiException;
import com.agora.helpdesk.ticket.Ticket;
import com.agora.helpdesk.ticket.TicketDtos.InterventionDto;
import com.agora.helpdesk.ticket.TicketEvent;
import com.agora.helpdesk.ticket.TicketEventRepository;
import com.agora.helpdesk.ticket.TicketRepository;
import com.agora.helpdesk.ticket.TicketStatus;
import com.agora.helpdesk.user.AppUser;
import com.agora.helpdesk.user.Role;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class InterventionController {

    public record CompleteInterventionRequest(
            @NotBlank String summary,
            String detailsJson
    ) {}

    private final InterventionRepository interventionRepo;
    private final TicketRepository ticketRepo;
    private final TicketEventRepository eventRepo;
    private final AgoraTokenCodec tokenCodec;

    public InterventionController(
            InterventionRepository interventionRepo,
            TicketRepository ticketRepo,
            TicketEventRepository eventRepo,
            AgoraTokenCodec tokenCodec) {
        this.interventionRepo = interventionRepo;
        this.ticketRepo = ticketRepo;
        this.eventRepo = eventRepo;
        this.tokenCodec = tokenCodec;
    }

    @PostMapping("/tickets/{ticketId}/interventions/start")
    @PreAuthorize("hasAnyRole('TECHNICIAN','DISPATCHER')")
    @Transactional
    public InterventionDto startIntervention(@PathVariable UUID ticketId) {
        AppUser me = tokenCodec.requireCurrentUser();
        Ticket ticket = ticketRepo.findById(ticketId)
                .orElseThrow(() -> ApiException.notFound("Ticket introuvable."));
        ensureCanIntervene(ticket, me);

        Optional<Intervention> existing = interventionRepo.findFirstByTicketIdAndStatusInOrderByStartedAtDesc(
                ticketId, Set.of(InterventionStatus.IN_PROGRESS, InterventionStatus.PAUSED));
        if (existing.isPresent()) {
            Intervention active = existing.get();
            if (active.getStatus() == InterventionStatus.PAUSED) {
                return resumeIntervention(active.getId());
            }
            return InterventionDto.from(active);
        }

        Intervention iv = new Intervention();
        iv.setTicket(ticket);
        iv.setTechnician(me);
        iv.setStatus(InterventionStatus.IN_PROGRESS);
        iv.setStartedAt(Instant.now());

        WorkSession ws = new WorkSession();
        ws.setIntervention(iv);
        ws.setStartedAt(Instant.now());
        iv.getSessions().add(ws);

        TicketStatus prev = ticket.getStatus();
        ticket.setStatus(TicketStatus.IN_PROGRESS);
        ticketRepo.save(ticket);
        logEvent(ticket, me, "INTERVENTION_STARTED", prev, TicketStatus.IN_PROGRESS, "Intervention débutée par " + me.getFullName());

        return InterventionDto.from(interventionRepo.save(iv));
    }

    @PostMapping("/interventions/{id}/pause")
    @PreAuthorize("hasAnyRole('TECHNICIAN','DISPATCHER')")
    @Transactional
    public InterventionDto pauseIntervention(@PathVariable UUID id) {
        AppUser me = tokenCodec.requireCurrentUser();
        Intervention iv = requireIntervention(id, me);
        if (iv.getStatus() == InterventionStatus.PAUSED) {
            return InterventionDto.from(iv);
        }
        if (iv.getStatus() != InterventionStatus.IN_PROGRESS) {
            throw ApiException.badRequest("L'intervention est déjà clôturée.");
        }
        Instant now = Instant.now();
        for (WorkSession s : iv.getSessions()) {
            if (s.getEndedAt() == null) {
                s.setEndedAt(now);
            }
        }
        iv.setStatus(InterventionStatus.PAUSED);
        iv.setEffectiveMinutes(computeMinutes(iv.getSessions(), now));

        Ticket t = iv.getTicket();
        TicketStatus prev = t.getStatus();
        t.setStatus(TicketStatus.ON_HOLD);
        ticketRepo.save(t);
        logEvent(t, me, "INTERVENTION_PAUSED", prev, TicketStatus.ON_HOLD, "Mise en pause par " + me.getFullName());

        return InterventionDto.from(interventionRepo.save(iv));
    }

    @PostMapping("/interventions/{id}/resume")
    @PreAuthorize("hasAnyRole('TECHNICIAN','DISPATCHER')")
    @Transactional
    public InterventionDto resumeIntervention(@PathVariable UUID id) {
        AppUser me = tokenCodec.requireCurrentUser();
        Intervention iv = requireIntervention(id, me);
        if (iv.getStatus() == InterventionStatus.IN_PROGRESS) {
            return InterventionDto.from(iv);
        }
        if (iv.getStatus() != InterventionStatus.PAUSED) {
            throw ApiException.badRequest("L'intervention est déjà clôturée.");
        }
        WorkSession ws = new WorkSession();
        ws.setIntervention(iv);
        ws.setStartedAt(Instant.now());
        iv.getSessions().add(ws);
        iv.setStatus(InterventionStatus.IN_PROGRESS);

        Ticket t = iv.getTicket();
        TicketStatus prev = t.getStatus();
        t.setStatus(TicketStatus.IN_PROGRESS);
        ticketRepo.save(t);
        logEvent(t, me, "INTERVENTION_RESUMED", prev, TicketStatus.IN_PROGRESS, "Reprise de l'intervention par " + me.getFullName());

        return InterventionDto.from(interventionRepo.save(iv));
    }

    @PostMapping("/interventions/{id}/complete")
    @PreAuthorize("hasAnyRole('TECHNICIAN','DISPATCHER')")
    @Transactional
    public InterventionDto completeIntervention(
            @PathVariable UUID id,
            @Valid @RequestBody CompleteInterventionRequest req) {
        AppUser me = tokenCodec.requireCurrentUser();
        Intervention iv = requireIntervention(id, me);
        if (iv.getStatus() == InterventionStatus.COMPLETED) {
            throw ApiException.badRequest("Cette intervention est déjà clôturée.");
        }
        Instant now = Instant.now();
        for (WorkSession s : iv.getSessions()) {
            if (s.getEndedAt() == null) {
                s.setEndedAt(now);
            }
        }
        iv.setStatus(InterventionStatus.COMPLETED);
        iv.setEndedAt(now);
        iv.setEffectiveMinutes(Math.max(1, computeMinutes(iv.getSessions(), now)));
        iv.setSummary(req.summary().trim());
        iv.setDetailsJson(req.detailsJson());

        Ticket t = iv.getTicket();
        TicketStatus prev = t.getStatus();
        t.setStatus(TicketStatus.RESOLVED);
        t.setResolvedAt(now);
        ticketRepo.save(t);
        logEvent(t, me, "INTERVENTION_COMPLETED", prev, TicketStatus.RESOLVED,
                "Intervention terminée (" + iv.getEffectiveMinutes() + " min) : " + iv.getSummary());

        return InterventionDto.from(interventionRepo.save(iv));
    }

    private Intervention requireIntervention(UUID id, AppUser me) {
        Intervention iv = interventionRepo.findById(id)
                .orElseThrow(() -> ApiException.notFound("Intervention introuvable."));
        ensureCanIntervene(iv.getTicket(), me);
        return iv;
    }

    private void ensureCanIntervene(Ticket ticket, AppUser me) {
        if (me.hasRole(Role.DISPATCHER)) {
            if (ticket.getAssignee() == null) {
                ticket.setAssignee(me);
                ticket.setAssignedAt(Instant.now());
            }
            return;
        }
        if (ticket.getAssignee() == null || !ticket.getAssignee().getId().equals(me.getId())) {
            throw ApiException.forbidden("Vous devez être le technicien assigné à ce ticket.");
        }
    }

    private int computeMinutes(List<WorkSession> sessions, Instant fallbackEnd) {
        long seconds = 0L;
        for (WorkSession s : sessions) {
            Instant end = s.getEndedAt() != null ? s.getEndedAt() : fallbackEnd;
            seconds += Math.max(0L, Duration.between(s.getStartedAt(), end).getSeconds());
        }
        return (int) Math.max(1L, Math.round(seconds / 60.0));
    }

    private void logEvent(Ticket t, AppUser actor, String type, TicketStatus from, TicketStatus to, String note) {
        TicketEvent ev = new TicketEvent();
        ev.setTicket(t);
        ev.setActor(actor);
        ev.setEventType(type);
        ev.setFromStatus(from);
        ev.setToStatus(to);
        ev.setNote(note);
        eventRepo.save(ev);
    }
}
