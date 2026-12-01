package com.agora.helpdesk.project;

import com.agora.helpdesk.auth.AgoraTokenCodec;
import com.agora.helpdesk.common.ApiException;
import com.agora.helpdesk.ticket.Priority;
import com.agora.helpdesk.ticket.TicketRepository;
import com.agora.helpdesk.ticket.TicketStatus;
import com.agora.helpdesk.user.AppUser;
import com.agora.helpdesk.user.ClientOrg;
import com.agora.helpdesk.user.ClientOrgRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/management")
@PreAuthorize("hasAnyRole('COORDINATOR','DIRECTOR','SUPER_ADMIN')")
public class ManagementController {

    public record MetricsOverviewDto(
            long totalTickets,
            long unassignedTickets,
            long inProgressTickets,
            long onHoldTickets,
            long resolvedTickets,
            long criticalTickets,
            long highPriorityTickets,
            Map<String, Long> byStatus,
            Map<String, Long> byPriority
    ) {}

    public record ProjectDto(
            UUID id,
            String code,
            String name,
            String description,
            ProjectStatus status,
            Integer progressPct,
            UUID clientOrgId,
            String clientOrgName,
            String ownerFullName,
            LocalDate startDate,
            LocalDate dueDate
    ) {
        public static ProjectDto from(Project p) {
            return new ProjectDto(
                    p.getId(),
                    p.getCode(),
                    p.getName(),
                    p.getDescription(),
                    p.getStatus(),
                    p.getProgressPct(),
                    p.getClientOrg() != null ? p.getClientOrg().getId() : null,
                    p.getClientOrg() != null ? p.getClientOrg().getName() : "Interne",
                    p.getOwner().getFullName(),
                    p.getStartDate(),
                    p.getDueDate()
            );
        }
    }

    public record CreateProjectRequest(
            @NotBlank String code,
            @NotBlank String name,
            String description,
            ProjectStatus status,
            Integer progressPct,
            UUID clientOrgId,
            LocalDate startDate,
            LocalDate dueDate
    ) {}

    private final TicketRepository ticketRepo;
    private final ProjectRepository projectRepo;
    private final ClientOrgRepository clientOrgRepo;
    private final AgoraTokenCodec tokenCodec;

    public ManagementController(
            TicketRepository ticketRepo,
            ProjectRepository projectRepo,
            ClientOrgRepository clientOrgRepo,
            AgoraTokenCodec tokenCodec) {
        this.ticketRepo = ticketRepo;
        this.projectRepo = projectRepo;
        this.clientOrgRepo = clientOrgRepo;
        this.tokenCodec = tokenCodec;
    }

    @GetMapping("/metrics")
    @Transactional(readOnly = true)
    public MetricsOverviewDto getMetrics() {
        long total = ticketRepo.count();
        long cNew = ticketRepo.countByStatus(TicketStatus.NEW);
        long cAssigned = ticketRepo.countByStatus(TicketStatus.ASSIGNED);
        long cInProgress = ticketRepo.countByStatus(TicketStatus.IN_PROGRESS);
        long cOnHold = ticketRepo.countByStatus(TicketStatus.ON_HOLD);
        long cResolved = ticketRepo.countByStatus(TicketStatus.RESOLVED);
        long cClosed = ticketRepo.countByStatus(TicketStatus.CLOSED);

        long pLow = ticketRepo.countByPriority(Priority.LOW);
        long pMed = ticketRepo.countByPriority(Priority.MEDIUM);
        long pHigh = ticketRepo.countByPriority(Priority.HIGH);
        long pCrit = ticketRepo.countByPriority(Priority.CRITICAL);

        return new MetricsOverviewDto(
                total,
                cNew,
                cAssigned + cInProgress,
                cOnHold,
                cResolved + cClosed,
                pCrit,
                pHigh,
                Map.of(
                        "NEW", cNew,
                        "ASSIGNED", cAssigned,
                        "IN_PROGRESS", cInProgress,
                        "ON_HOLD", cOnHold,
                        "RESOLVED", cResolved,
                        "CLOSED", cClosed
                ),
                Map.of(
                        "LOW", pLow,
                        "MEDIUM", pMed,
                        "HIGH", pHigh,
                        "CRITICAL", pCrit
                )
        );
    }

    @GetMapping("/projects")
    @Transactional(readOnly = true)
    public List<ProjectDto> listProjects() {
        return projectRepo.findAllByOrderByCreatedAtDesc().stream().map(ProjectDto::from).toList();
    }

    @PostMapping("/projects")
    @Transactional
    public ProjectDto createProject(@Valid @RequestBody CreateProjectRequest req) {
        AppUser me = tokenCodec.requireCurrentUser();
        Project p = new Project();
        p.setCode(req.code().trim().toUpperCase());
        p.setName(req.name().trim());
        p.setDescription(req.description());
        p.setStatus(req.status() != null ? req.status() : ProjectStatus.PLANNED);
        p.setProgressPct(req.progressPct() != null ? req.progressPct() : 0);
        if (req.clientOrgId() != null) {
            ClientOrg org = clientOrgRepo.findById(req.clientOrgId())
                    .orElseThrow(() -> ApiException.notFound("Société cliente introuvable."));
            p.setClientOrg(org);
        }
        p.setOwner(me);
        p.setStartDate(req.startDate());
        p.setDueDate(req.dueDate());
        return ProjectDto.from(projectRepo.save(p));
    }
}
