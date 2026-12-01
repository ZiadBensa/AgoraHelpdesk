package com.agora.helpdesk.ticket;

import com.agora.helpdesk.auth.AgoraTokenCodec;
import com.agora.helpdesk.common.ApiException;
import com.agora.helpdesk.intervention.InterventionRepository;
import com.agora.helpdesk.notification.InternalNotificationService;
import com.agora.helpdesk.ticket.TicketDtos.*;
import com.agora.helpdesk.user.AppUser;
import com.agora.helpdesk.user.AppUserRepository;
import com.agora.helpdesk.user.Role;
import jakarta.validation.Valid;
import java.time.Instant;
import java.time.Year;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class TicketController {

    private final TicketRepository ticketRepo;
    private final CategoryRepository categoryRepo;
    private final TicketEventRepository eventRepo;
    private final TicketCommentRepository commentRepo;
    private final InterventionRepository interventionRepo;
    private final AppUserRepository userRepo;
    private final InternalNotificationService notifyService;
    private final AgoraTokenCodec tokenCodec;

    public TicketController(
            TicketRepository ticketRepo,
            CategoryRepository categoryRepo,
            TicketEventRepository eventRepo,
            TicketCommentRepository commentRepo,
            InterventionRepository interventionRepo,
            AppUserRepository userRepo,
            InternalNotificationService notifyService,
            AgoraTokenCodec tokenCodec) {
        this.ticketRepo = ticketRepo;
        this.categoryRepo = categoryRepo;
        this.eventRepo = eventRepo;
        this.commentRepo = commentRepo;
        this.interventionRepo = interventionRepo;
        this.userRepo = userRepo;
        this.notifyService = notifyService;
        this.tokenCodec = tokenCodec;
    }

    @GetMapping("/categories")
    public List<CategoryDto> categories() {
        return categoryRepo.findByActiveTrueOrderByLabelAsc().stream().map(CategoryDto::from).toList();
    }

    @GetMapping("/tickets")
    @Transactional(readOnly = true)
    public List<TicketSummaryDto> listTickets(@RequestParam(defaultValue = "AUTO") String scope) {
        AppUser me = tokenCodec.requireCurrentUser();
        List<Ticket> list;
        if (me.hasRole(Role.CLIENT)) {
            if (me.getClientOrg() == null) {
                throw ApiException.badRequest("Compte client non rattaché à une société.");
            }
            list = ticketRepo.findByClientOrgIdOrderByCreatedAtDesc(me.getClientOrg().getId());
        } else if ("ASSIGNED".equalsIgnoreCase(scope)
                || (me.hasRole(Role.TECHNICIAN) && !me.hasRole(Role.DISPATCHER)
                && !me.hasRole(Role.COORDINATOR) && !me.hasRole(Role.DIRECTOR) && !me.hasRole(Role.SUPER_ADMIN))) {
            list = ticketRepo.findByAssigneeIdOrderByCreatedAtDesc(me.getId());
        } else {
            list = ticketRepo.findAllByOrderByCreatedAtDesc();
        }
        return list.stream().map(TicketSummaryDto::from).toList();
    }

    @PostMapping("/tickets")
    @PreAuthorize("hasRole('CLIENT')")
    @Transactional
    public TicketDetailDto createTicket(@Valid @RequestBody TicketCreateRequest req) {
        AppUser me = tokenCodec.requireCurrentUser();
        if (me.getClientOrg() == null) {
            throw ApiException.badRequest("Aucune organisation associée au compte client.");
        }
        Category cat = categoryRepo.findById(req.categoryId())
                .orElseThrow(() -> ApiException.notFound("Catégorie introuvable."));

        ticketRepo.syncReferenceSequence();
        long seq = ticketRepo.nextReferenceNumber();
        String ref = String.format("TCK-%d-%06d", Year.now().getValue(), seq);

        Ticket t = new Ticket();
        t.setReference(ref);
        t.setTitle(req.title().trim());
        t.setDescription(req.description().trim());
        t.setStatus(TicketStatus.NEW);
        t.setPriority(req.priority());
        t.setCategory(cat);
        t.setClientOrg(me.getClientOrg());
        t.setRequester(me);
        Ticket saved = ticketRepo.save(t);

        addEvent(saved, me, "TICKET_CREATED", null, TicketStatus.NEW, "Créé par " + me.getFullName());
        notifyService.notifyDispatchersNewTicket(saved);
        return toDetail(saved, me);
    }

    @GetMapping("/tickets/{id}")
    @Transactional(readOnly = true)
    public TicketDetailDto getTicket(@PathVariable UUID id) {
        AppUser me = tokenCodec.requireCurrentUser();
        Ticket t = requireAccessibleTicket(id, me);
        return toDetail(t, me);
    }

    @PutMapping("/tickets/{id}/assignment")
    @PreAuthorize("hasRole('DISPATCHER')")
    @Transactional
    public TicketDetailDto assignTicket(@PathVariable UUID id, @Valid @RequestBody AssignmentRequest req) {
        AppUser me = tokenCodec.requireCurrentUser();
        Ticket t = ticketRepo.findById(id).orElseThrow(() -> ApiException.notFound("Ticket introuvable."));
        if (req.version() != null && !Objects.equals(req.version(), t.getVersion())) {
            throw ApiException.conflict("Le ticket a déjà été affecté ou modifié par un autre Cadrant.");
        }
        AppUser tech = userRepo.findById(req.technicianId())
                .orElseThrow(() -> ApiException.notFound("Technicien introuvable."));
        if (!tech.isActive() || (!tech.hasRole(Role.TECHNICIAN) && !tech.hasRole(Role.DISPATCHER))) {
            throw ApiException.badRequest("L'utilisateur cible n'est pas un technicien actif.");
        }

        TicketStatus prev = t.getStatus();
        t.setAssignee(tech);
        t.setAssignedAt(Instant.now());
        if (prev == TicketStatus.NEW) {
            t.setStatus(TicketStatus.ASSIGNED);
        }
        Ticket saved = ticketRepo.save(t);

        boolean selfAssign = me.getId().equals(tech.getId());
        String evType = selfAssign ? "TICKET_SELF_ASSIGNED" : "TICKET_ASSIGNED";
        String note = selfAssign
                ? "Auto-affecté par le Cadrant " + me.getFullName()
                : "Affecté à " + tech.getFullName() + " par " + me.getFullName();
        addEvent(saved, me, evType, prev, saved.getStatus(), note);
        notifyService.notifyAssignedTechnician(saved, tech, me);
        return toDetail(saved, me);
    }

    @PostMapping("/tickets/{id}/comments")
    @Transactional
    public CommentDto addComment(@PathVariable UUID id, @Valid @RequestBody CommentCreateRequest req) {
        AppUser me = tokenCodec.requireCurrentUser();
        Ticket t = requireAccessibleTicket(id, me);
        TicketComment c = new TicketComment();
        c.setTicket(t);
        c.setAuthor(me);
        c.setContent(req.content().trim());
        c.setInternal(!me.hasRole(Role.CLIENT) && req.internal());
        return CommentDto.from(commentRepo.save(c));
    }

    @GetMapping("/dispatch/technicians")
    @PreAuthorize("hasAnyRole('DISPATCHER','COORDINATOR','DIRECTOR','SUPER_ADMIN')")
    @Transactional(readOnly = true)
    public List<TechnicianWorkloadDto> listTechniciansWithWorkload() {
        List<AppUser> techs = userRepo.findByRolesIn(Set.of(Role.TECHNICIAN, Role.DISPATCHER));
        Set<TicketStatus> openStatuses = Set.of(TicketStatus.ASSIGNED, TicketStatus.IN_PROGRESS, TicketStatus.ON_HOLD);
        return techs.stream()
                .filter(AppUser::isActive)
                .map(u -> new TechnicianWorkloadDto(
                        u.getId(),
                        u.getFullName(),
                        u.getEmail(),
                        u.hasRole(Role.DISPATCHER),
                        ticketRepo.countByAssigneeIdAndStatusIn(u.getId(), openStatuses)
                ))
                .toList();
    }

    private Ticket requireAccessibleTicket(UUID id, AppUser me) {
        Ticket t = ticketRepo.findById(id).orElseThrow(() -> ApiException.notFound("Ticket introuvable."));
        if (me.hasRole(Role.CLIENT)) {
            if (me.getClientOrg() == null || !t.getClientOrg().getId().equals(me.getClientOrg().getId())) {
                throw ApiException.forbidden("Accès interdit à ce ticket.");
            }
        } else if (me.hasRole(Role.TECHNICIAN) && !me.hasRole(Role.DISPATCHER)
                && !me.hasRole(Role.COORDINATOR) && !me.hasRole(Role.DIRECTOR) && !me.hasRole(Role.SUPER_ADMIN)) {
            if (t.getAssignee() == null || !t.getAssignee().getId().equals(me.getId())) {
                throw ApiException.forbidden("Ce ticket ne vous est pas assigné.");
            }
        }
        return t;
    }

    private TicketDetailDto toDetail(Ticket t, AppUser viewer) {
        List<TicketEventDto> events = eventRepo.findByTicketIdOrderByOccurredAtAsc(t.getId())
                .stream().map(TicketEventDto::from).toList();
        List<CommentDto> comments = (viewer.hasRole(Role.CLIENT)
                ? commentRepo.findByTicketIdAndInternalFalseOrderByCreatedAtAsc(t.getId())
                : commentRepo.findByTicketIdOrderByCreatedAtAsc(t.getId()))
                .stream().map(CommentDto::from).toList();
        List<InterventionDto> interventions = interventionRepo.findByTicketIdOrderByStartedAtDesc(t.getId())
                .stream().map(InterventionDto::from).toList();
        return new TicketDetailDto(
                t.getId(),
                t.getReference(),
                t.getTitle(),
                t.getDescription(),
                t.getStatus(),
                t.getPriority(),
                CategoryDto.from(t.getCategory()),
                t.getClientOrg().getId(),
                t.getClientOrg().getName(),
                UserLiteDto.from(t.getRequester()),
                UserLiteDto.from(t.getAssignee()),
                t.getCreatedAt(),
                t.getAssignedAt(),
                t.getResolvedAt(),
                t.getVersion(),
                events,
                comments,
                interventions
        );
    }

    private void addEvent(Ticket t, AppUser actor, String type, TicketStatus from, TicketStatus to, String note) {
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
