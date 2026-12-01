package com.agora.helpdesk.config;

import com.agora.helpdesk.integration.ad.AuthProviderType;
import com.agora.helpdesk.project.Project;
import com.agora.helpdesk.project.ProjectRepository;
import com.agora.helpdesk.project.ProjectStatus;
import com.agora.helpdesk.ticket.Category;
import com.agora.helpdesk.ticket.CategoryRepository;
import com.agora.helpdesk.ticket.Priority;
import com.agora.helpdesk.ticket.Ticket;
import com.agora.helpdesk.ticket.TicketEvent;
import com.agora.helpdesk.ticket.TicketEventRepository;
import com.agora.helpdesk.ticket.TicketRepository;
import com.agora.helpdesk.ticket.TicketStatus;
import com.agora.helpdesk.user.AppUser;
import com.agora.helpdesk.user.AppUserRepository;
import com.agora.helpdesk.user.ClientOrg;
import com.agora.helpdesk.user.ClientOrgRepository;
import com.agora.helpdesk.user.Role;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class MvpDataSeeder implements CommandLineRunner {

    private final ClientOrgRepository clientOrgRepository;
    private final AppUserRepository userRepository;
    private final CategoryRepository categoryRepository;
    private final TicketRepository ticketRepository;
    private final TicketEventRepository ticketEventRepository;
    private final ProjectRepository projectRepository;
    private final PasswordEncoder passwordEncoder;

    public MvpDataSeeder(
            ClientOrgRepository clientOrgRepository,
            AppUserRepository userRepository,
            CategoryRepository categoryRepository,
            TicketRepository ticketRepository,
            TicketEventRepository ticketEventRepository,
            ProjectRepository projectRepository,
            PasswordEncoder passwordEncoder) {
        this.clientOrgRepository = clientOrgRepository;
        this.userRepository = userRepository;
        this.categoryRepository = categoryRepository;
        this.ticketRepository = ticketRepository;
        this.ticketEventRepository = ticketEventRepository;
        this.projectRepository = projectRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        ticketRepository.syncReferenceSequence();
        if (userRepository.count() > 0) {
            userRepository.findAll().forEach(u -> {
                if (!u.isActive()) {
                    u.setActive(true);
                    userRepository.save(u);
                }
            });
            return;
        }
        String defaultHash = passwordEncoder.encode("Agora2026!");

        ClientOrg org1 = createOrg("ACME-CORP", "ACME Industries SA", "contact@acme-industries.fr", "+33 1 40 50 60 70");
        ClientOrg org2 = createOrg("NOVA-LOG", "Nova Logistique", "it@novalog.fr", "+33 4 72 10 20 30");

        createUser("superadmin@agora.local", "Amine", "SuperAdmin", null, Set.of(Role.SUPER_ADMIN), defaultHash);
        AppUser cadrant1 = createUser("cadrant1@agora.local", "Karim", "Bennani (Cadrant)", null, Set.of(Role.DISPATCHER, Role.TECHNICIAN), defaultHash);
        AppUser cadrant2 = createUser("cadrant2@agora.local", "Lucas", "Moreau (Cadrant)", null, Set.of(Role.DISPATCHER, Role.TECHNICIAN), defaultHash);
        AppUser tech1 = createUser("tech1@agora.local", "Mehdi", "Alami", null, Set.of(Role.TECHNICIAN), defaultHash);
        AppUser tech2 = createUser("tech2@agora.local", "Thomas", "Leroy", null, Set.of(Role.TECHNICIAN), defaultHash);
        AppUser coord = createUser("coordinatrice@agora.local", "Sofia", "Garnier", null, Set.of(Role.COORDINATOR), defaultHash);
        createUser("directeur@agora.local", "Marc", "Delmas", null, Set.of(Role.DIRECTOR), defaultHash);

        AppUser client1 = createUser("client@acme.fr", "Claire", "Dubois", org1, Set.of(Role.CLIENT), defaultHash);
        AppUser client2 = createUser("client@novalog.fr", "Julien", "Fabre", org2, Set.of(Role.CLIENT), defaultHash);

        List<Category> cats = categoryRepository.findAll();
        if (!cats.isEmpty()) {
            Category infra = cats.get(0);
            Category network = cats.size() > 1 ? cats.get(1) : infra;

            Ticket t1 = new Ticket();
            t1.setReference(String.format("TCK-2026-%06d", ticketRepository.nextReferenceNumber()));
            t1.setTitle("Panne tunnel VPN inter-sites Lyon / Paris");
            t1.setDescription("Le tunnel IPsec principal est tombé à 07h45. Les équipes logistiques n'accèdent plus à l'ERP central.");
            t1.setStatus(TicketStatus.NEW);
            t1.setPriority(Priority.CRITICAL);
            t1.setCategory(network);
            t1.setClientOrg(org1);
            t1.setRequester(client1);
            t1 = ticketRepository.save(t1);
            recordEvent(t1, client1, "TICKET_CREATED", null, TicketStatus.NEW, "Ticket créé par le client");

            Ticket t2 = new Ticket();
            t2.setReference(String.format("TCK-2026-%06d", ticketRepository.nextReferenceNumber()));
            t2.setTitle("Saturation volumétrie serveur fichiers SRV-NAS02");
            t2.setDescription("Alerte seuil 95 % dépassé sur la partition de partage comptabilité.");
            t2.setStatus(TicketStatus.ASSIGNED);
            t2.setPriority(Priority.HIGH);
            t2.setCategory(infra);
            t2.setClientOrg(org2);
            t2.setRequester(client2);
            t2.setAssignee(tech1);
            t2.setAssignedAt(Instant.now());
            t2 = ticketRepository.save(t2);
            recordEvent(t2, client2, "TICKET_CREATED", null, TicketStatus.NEW, "Ticket créé par le client");
            recordEvent(t2, cadrant1, "TICKET_ASSIGNED", TicketStatus.NEW, TicketStatus.ASSIGNED, "Assigné à " + tech1.getFullName());

            Ticket t3 = new Ticket();
            t3.setReference(String.format("TCK-2026-%06d", ticketRepository.nextReferenceNumber()));
            t3.setTitle("Migration certificat SSL passerelle mail");
            t3.setDescription("Renouvellement annuel et déploiement sur le reverse-proxy.");
            t3.setStatus(TicketStatus.ASSIGNED);
            t3.setPriority(Priority.MEDIUM);
            t3.setCategory(infra);
            t3.setClientOrg(org1);
            t3.setRequester(client1);
            t3.setAssignee(cadrant2);
            t3.setAssignedAt(Instant.now());
            t3 = ticketRepository.save(t3);
            recordEvent(t3, cadrant2, "TICKET_SELF_ASSIGNED", TicketStatus.NEW, TicketStatus.ASSIGNED, "Auto-affecté par le Cadrant");
        }

        Project p1 = new Project();
        p1.setCode("PRJ-2026-01");
        p1.setName("Refonte cœur de réseau & Firewalling ACME");
        p1.setDescription("Remplacement cluster FortiGate et segmentation VLAN production.");
        p1.setStatus(ProjectStatus.IN_PROGRESS);
        p1.setProgressPct(65);
        p1.setClientOrg(org1);
        p1.setOwner(coord);
        p1.setStartDate(LocalDate.now().minusDays(30));
        p1.setDueDate(LocalDate.now().plusDays(45));
        projectRepository.save(p1);

        Project p2 = new Project();
        p2.setCode("PRJ-2026-02");
        p2.setName("Audit PRA & Sauvegardes externalisées Nova Logistique");
        p2.setDescription("Tests de restauration et mise en conformité immuabilité.");
        p2.setStatus(ProjectStatus.PLANNED);
        p2.setProgressPct(20);
        p2.setClientOrg(org2);
        p2.setOwner(tech2);
        p2.setStartDate(LocalDate.now().plusDays(7));
        p2.setDueDate(LocalDate.now().plusDays(60));
        projectRepository.save(p2);
    }

    private ClientOrg createOrg(String code, String name, String email, String phone) {
        ClientOrg org = new ClientOrg();
        org.setCode(code);
        org.setName(name);
        org.setContactEmail(email);
        org.setPhone(phone);
        org.setActive(true);
        return clientOrgRepository.save(org);
    }

    private AppUser createUser(String email, String firstName, String lastName, ClientOrg org, Set<Role> roles, String hash) {
        AppUser u = new AppUser();
        u.setAuthProvider(AuthProviderType.LOCAL);
        u.setEmail(email);
        u.setFirstName(firstName);
        u.setLastName(lastName);
        u.setClientOrg(org);
        u.getRoles().addAll(roles);
        u.setPasswordHash(hash);
        u.setActive(true);
        return userRepository.save(u);
    }

    private void recordEvent(Ticket t, AppUser actor, String type, TicketStatus from, TicketStatus to, String note) {
        TicketEvent ev = new TicketEvent();
        ev.setTicket(t);
        ev.setActor(actor);
        ev.setEventType(type);
        ev.setFromStatus(from);
        ev.setToStatus(to);
        ev.setNote(note);
        ticketEventRepository.save(ev);
    }
}
