package com.agora.helpdesk.admin;

import com.agora.helpdesk.admin.AdminDtos.*;
import com.agora.helpdesk.common.ApiException;
import com.agora.helpdesk.integration.ad.AuthProviderType;
import com.agora.helpdesk.notification.InternalNotificationService;
import com.agora.helpdesk.notification.MailOutbox;
import com.agora.helpdesk.notification.MailOutboxRepository;
import com.agora.helpdesk.notification.SmtpSettings;
import com.agora.helpdesk.notification.SmtpSettingsRepository;
import com.agora.helpdesk.user.AppUser;
import com.agora.helpdesk.user.AppUserRepository;
import com.agora.helpdesk.user.ClientOrg;
import com.agora.helpdesk.user.ClientOrgRepository;
import com.agora.helpdesk.user.Role;
import jakarta.validation.Valid;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin")
public class SuperAdminController {

    private final ClientOrgRepository orgRepo;
    private final AppUserRepository userRepo;
    private final SmtpSettingsRepository smtpRepo;
    private final MailOutboxRepository outboxRepo;
    private final InternalNotificationService notifyService;
    private final PasswordEncoder encoder;

    public SuperAdminController(
            ClientOrgRepository orgRepo,
            AppUserRepository userRepo,
            SmtpSettingsRepository smtpRepo,
            MailOutboxRepository outboxRepo,
            InternalNotificationService notifyService,
            PasswordEncoder encoder) {
        this.orgRepo = orgRepo;
        this.userRepo = userRepo;
        this.smtpRepo = smtpRepo;
        this.outboxRepo = outboxRepo;
        this.notifyService = notifyService;
        this.encoder = encoder;
    }

    @GetMapping("/client-orgs")
    public List<ClientOrgDto> listOrgs() {
        return orgRepo.findAllByOrderByNameAsc().stream().map(ClientOrgDto::from).toList();
    }

    @PostMapping("/client-orgs")
    @Transactional
    public ClientOrgDto createOrg(@Valid @RequestBody CreateClientOrgRequest req) {
        if (orgRepo.findByCodeIgnoreCase(req.code().trim()).isPresent()) {
            throw ApiException.conflict("Code client déjà utilisé.");
        }
        ClientOrg org = new ClientOrg();
        org.setCode(req.code().trim().toUpperCase());
        org.setName(req.name().trim());
        org.setContactEmail(req.contactEmail());
        org.setPhone(req.phone());
        return ClientOrgDto.from(orgRepo.save(org));
    }

    @GetMapping("/clients")
    public List<UserAccountDto> listClients() {
        return userRepo.findAllClientUsers().stream().map(UserAccountDto::from).toList();
    }

    @PostMapping("/clients")
    @Transactional
    public UserAccountDto createClient(@Valid @RequestBody CreateClientUserRequest req) {
        if (userRepo.findByEmailIgnoreCase(req.email().trim()).isPresent()) {
            throw ApiException.conflict("Email déjà enregistré.");
        }
        ClientOrg org = orgRepo.findById(req.clientOrgId())
                .orElseThrow(() -> ApiException.notFound("Société cliente introuvable."));
        AppUser u = new AppUser();
        u.setAuthProvider(AuthProviderType.LOCAL);
        u.setEmail(req.email().trim().toLowerCase());
        u.setFirstName(req.firstName().trim());
        u.setLastName(req.lastName().trim());
        u.setPhone(req.phone());
        u.setClientOrg(org);
        u.getRoles().add(Role.CLIENT);
        u.setPasswordHash(encoder.encode(req.password()));
        return UserAccountDto.from(userRepo.save(u));
    }

    @GetMapping("/collaborators")
    public List<UserAccountDto> listCollaborators() {
        return userRepo.findAllInternalUsers().stream().map(UserAccountDto::from).toList();
    }

    @PostMapping("/collaborators")
    @Transactional
    public UserAccountDto createCollaborator(@Valid @RequestBody CreateCollaboratorRequest req) {
        if (userRepo.findByEmailIgnoreCase(req.email().trim()).isPresent()) {
            throw ApiException.conflict("Email déjà enregistré.");
        }
        AppUser u = new AppUser();
        u.setAuthProvider(AuthProviderType.LOCAL);
        u.setEmail(req.email().trim().toLowerCase());
        u.setFirstName(req.firstName().trim());
        u.setLastName(req.lastName().trim());
        u.setPhone(req.phone());
        u.getRoles().addAll(req.roles());
        if (u.getRoles().contains(Role.DISPATCHER)) {
            u.getRoles().add(Role.TECHNICIAN);
        }
        u.setPasswordHash(encoder.encode(req.password()));
        return UserAccountDto.from(userRepo.save(u));
    }

    @PatchMapping("/users/{id}")
    @Transactional
    public UserAccountDto updateUser(@PathVariable UUID id, @RequestBody UpdateUserStatusRequest req) {
        AppUser u = userRepo.findById(id).orElseThrow(() -> ApiException.notFound("Compte introuvable."));
        u.setActive(req.active());
        if (req.roles() != null && !req.roles().isEmpty()) {
            Set<Role> desired = new java.util.LinkedHashSet<>(req.roles());
            if (desired.contains(Role.DISPATCHER)) {
                desired.add(Role.TECHNICIAN);
            }
            if (!u.getRoles().equals(desired)) {
                u.getRoles().clear();
                u.getRoles().addAll(desired);
            }
        }
        return UserAccountDto.from(userRepo.save(u));
    }

    @GetMapping("/settings/smtp")
    public SmtpConfigDto getSmtp() {
        return SmtpConfigDto.from(notifyService.currentSettings());
    }

    @PutMapping("/settings/smtp")
    @Transactional
    public SmtpConfigDto saveSmtp(@Valid @RequestBody UpdateSmtpConfigRequest req) {
        SmtpSettings s = notifyService.currentSettings();
        s.setEnabled(req.enabled());
        s.setHost(req.host().trim());
        s.setPort(req.port());
        s.setUsername(req.username() != null ? req.username().trim() : "");
        if (req.password() != null && !req.password().isBlank()) {
            s.setPasswordSecret(req.password());
        }
        s.setFromAddress(req.fromAddress().trim());
        s.setFromName(req.fromName().trim());
        s.setStarttlsEnabled(req.starttlsEnabled());
        s.setSslEnabled(req.sslEnabled());
        s.setUpdatedAt(Instant.now());
        return SmtpConfigDto.from(smtpRepo.save(s));
    }

    @PostMapping("/settings/smtp/test")
    @Transactional
    public MailOutboxDto testSmtp(@Valid @RequestBody SmtpTestRequest req) {
        MailOutbox item = notifyService.enqueueTestMail(req.recipientEmail().trim());
        SmtpSettings cfg = notifyService.currentSettings();
        if (cfg.isEnabled()) {
            notifyService.deliverSingle(cfg, item);
        }
        return MailOutboxDto.from(item);
    }

    @GetMapping("/settings/smtp/outbox")
    public List<MailOutboxDto> listOutbox() {
        return outboxRepo.findTop30ByOrderByCreatedAtDesc().stream().map(MailOutboxDto::from).toList();
    }

    @GetMapping("/settings/placeholders")
    public List<PendingConfigPlaceholderDto> listPlaceholders() {
        return List.of(
                new PendingConfigPlaceholderDto("SLA_POLICY", "Politiques SLA & Délais", "En attente validation Direction",
                        List.of("Délais GTI/GTR par priorité", "Plages ouvrées", "Seuils d'escalade")),
                new PendingConfigPlaceholderDto("DISPATCH_RULES", "Règles de Cadrage & Affectation", "En attente validation Direction",
                        List.of("Quotas par technicien", "Spécialités techniques", "Mode de garde Cadrants")),
                new PendingConfigPlaceholderDto("INTERVENTION_SCHEMA", "Gabarit Détails d'Intervention", "En attente validation Direction",
                        List.of("Champs obligatoires de clôture", "Nomenclature pièces / actions", "Validation rapport")),
                new PendingConfigPlaceholderDto("KPI_CATALOG", "Catalogue Métriques Direction", "En attente validation Direction",
                        List.of("Formules KPI Coordinatrice", "Indicateurs Directeurs", "Périodicité d'agrégation")),
                new PendingConfigPlaceholderDto("AD_CONNECTOR", "Connecteur Active Directory (Post-MVP)", "Interface prête — Désactivé en MVP",
                        List.of("Serveur LDAPS On-Prem", "Mapping groupes AD", "Synchronisation GUID"))
        );
    }
}
