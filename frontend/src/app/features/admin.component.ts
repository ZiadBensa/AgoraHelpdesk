import { Component, OnInit, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ApiService } from '../core/api.service';
import {
  ClientOrgDto,
  MailOutboxDto,
  PendingConfigPlaceholderDto,
  Role,
  SmtpConfigDto,
  UserAccountDto
} from '../core/models';

@Component({
  standalone: true,
  selector: 'app-admin-workspace',
  imports: [CommonModule, FormsModule],
  template: `
    <div class="container">
      <div class="toolbar">
        <div>
          <h2 style="margin: 0;">Panneau Super Administrateur — Agora Helpdesk</h2>
          <div style="font-size: 12px; color: var(--text-muted);">
            Gestion des Clients, recrutement Collaborateurs/Techs, configuration SMTP Helpdesk Lab et panneaux de paramétrage Direction
          </div>
        </div>
        <button type="button" class="btn" (click)="refreshAll()">Actualiser</button>
      </div>

      @if (feedback()) {
        <div class="alert alert-info">{{ feedback() }}</div>
      }
      @if (errorMsg()) {
        <div class="alert alert-error">{{ errorMsg() }}</div>
      }

      <div class="tabs">
        <button type="button" class="tab-btn" [class.active]="tab() === 'CLIENTS'" (click)="tab.set('CLIENTS')">
          1. Sociétés &amp; Comptes Clients
        </button>
        <button type="button" class="tab-btn" [class.active]="tab() === 'COLLABORATORS'" (click)="tab.set('COLLABORATORS')">
          2. Collaborateurs Internes &amp; Recrutement Techs
        </button>
        <button type="button" class="tab-btn" [class.active]="tab() === 'SMTP'" (click)="tab.set('SMTP')">
          3. Configuration SMTP (Mail Helpdesk Lab)
        </button>
        <button type="button" class="tab-btn" [class.active]="tab() === 'PLACEHOLDERS'" (click)="tab.set('PLACEHOLDERS')">
          4. Panneaux de Paramétrage (Vides — Attente Directeurs)
        </button>
      </div>

      @if (tab() === 'CLIENTS') {
        <div style="display: grid; grid-template-columns: repeat(auto-fit, minmax(380px, 1fr)); gap: 1rem;">
          <div class="card">
            <h3>Ajouter une société cliente</h3>
            <form (ngSubmit)="addClientOrg()">
              <div class="form-grid">
                <div class="field">
                  <label>Code Société *</label>
                  <input type="text" name="orgCode" [(ngModel)]="orgCode" required placeholder="Ex: GLOBEX-FR" />
                </div>
                <div class="field">
                  <label>Raison sociale *</label>
                  <input type="text" name="orgName" [(ngModel)]="orgName" required placeholder="Ex: Globex France SAS" />
                </div>
                <div class="field">
                  <label>E-mail de contact</label>
                  <input type="email" name="orgEmail" [(ngModel)]="orgEmail" placeholder="contact@globex.fr" />
                </div>
                <div class="field">
                  <label>Téléphone</label>
                  <input type="text" name="orgPhone" [(ngModel)]="orgPhone" placeholder="+33 1 ..." />
                </div>
              </div>
              <button type="submit" class="btn btn-primary">Créer la société cliente</button>
            </form>
          </div>

          <div class="card">
            <h3>Ajouter un compte utilisateur Client</h3>
            <form (ngSubmit)="addClientUser()">
              <div class="form-grid">
                <div class="field">
                  <label>Société cliente *</label>
                  <select name="clientOrgId" [(ngModel)]="clientOrgId" required>
                    @for (o of orgs(); track o.id) {
                      <option [value]="o.id">{{ o.name }} ({{ o.code }})</option>
                    }
                  </select>
                </div>
                <div class="field">
                  <label>E-mail (Identifiant) *</label>
                  <input type="email" name="clientEmail" [(ngModel)]="clientEmail" required />
                </div>
                <div class="field">
                  <label>Prénom *</label>
                  <input type="text" name="clientFirstName" [(ngModel)]="clientFirstName" required />
                </div>
                <div class="field">
                  <label>Nom *</label>
                  <input type="text" name="clientLastName" [(ngModel)]="clientLastName" required />
                </div>
                <div class="field">
                  <label>Mot de passe initial *</label>
                  <input type="password" name="clientPassword" [(ngModel)]="clientPassword" required />
                </div>
              </div>
              <button type="submit" class="btn btn-primary">Créer le compte client</button>
            </form>
          </div>
        </div>

        <div class="card">
          <h3>Comptes Clients enregistrés ({{ clients().length }})</h3>
          <table class="data-table">
            <thead>
              <tr>
                <th>Société</th>
                <th>Nom complet</th>
                <th>E-mail</th>
                <th>Statut</th>
                <th>Dernière connexion</th>
                <th>Action</th>
              </tr>
            </thead>
            <tbody>
              @for (u of clients(); track u.id) {
                <tr>
                  <td><strong>{{ u.clientOrgName }}</strong></td>
                  <td>{{ u.fullName }}</td>
                  <td><code>{{ u.email }}</code></td>
                  <td><span class="badge">{{ u.active ? 'ACTIF' : 'DÉSACTIVÉ' }}</span></td>
                  <td>{{ u.lastLoginAt ? (u.lastLoginAt | date:'dd/MM/yyyy HH:mm') : 'Jamais' }}</td>
                  <td>
                    <button type="button" class="btn" (click)="toggleUserActive(u)">
                      {{ u.active ? 'Désactiver' : 'Réactiver' }}
                    </button>
                  </td>
                </tr>
              }
            </tbody>
          </table>
        </div>
      }

      @if (tab() === 'COLLABORATORS') {
        <div class="card">
          <h3>Recruter / Ajouter un collaborateur interne (Technicien, Cadrant, Coordinatrice, Directeur)</h3>
          <form (ngSubmit)="addCollaborator()">
            <div class="form-grid">
              <div class="field">
                <label>Prénom *</label>
                <input type="text" name="collabFirst" [(ngModel)]="collabFirstName" required />
              </div>
              <div class="field">
                <label>Nom *</label>
                <input type="text" name="collabLast" [(ngModel)]="collabLastName" required />
              </div>
              <div class="field">
                <label>E-mail professionnel *</label>
                <input type="email" name="collabEmail" [(ngModel)]="collabEmail" required placeholder="prenom.nom@agora.local" />
              </div>
              <div class="field">
                <label>Rôle principal *</label>
                <select name="collabRole" [(ngModel)]="collabRole" required>
                  <option value="TECHNICIAN">TECHNICIAN — Technicien d'intervention</option>
                  <option value="DISPATCHER">DISPATCHER — Cadrant (accès total + affectation + interventions)</option>
                  <option value="COORDINATOR">COORDINATOR — Coordinatrice administrative</option>
                  <option value="DIRECTOR">DIRECTOR — Directeur</option>
                  <option value="SUPER_ADMIN">SUPER_ADMIN — Super Administrateur</option>
                </select>
              </div>
              <div class="field">
                <label>Mot de passe initial *</label>
                <input type="password" name="collabPwd" [(ngModel)]="collabPassword" required />
              </div>
            </div>
            <button type="submit" class="btn btn-primary">Ajouter le collaborateur</button>
          </form>
        </div>

        <div class="card">
          <h3>Collaborateurs internes ({{ collaborators().length }})</h3>
          <table class="data-table">
            <thead>
              <tr>
                <th>Nom complet</th>
                <th>E-mail</th>
                <th>Rôles</th>
                <th>Statut</th>
                <th>Actions</th>
              </tr>
            </thead>
            <tbody>
              @for (c of collaborators(); track c.id) {
                <tr>
                  <td><strong>{{ c.fullName }}</strong></td>
                  <td><code>{{ c.email }}</code></td>
                  <td>{{ c.roles.join(', ') }}</td>
                  <td><span class="badge">{{ c.active ? 'ACTIF' : 'DÉSACTIVÉ' }}</span></td>
                  <td style="display: flex; gap: 0.4rem;">
                    <button type="button" class="btn" (click)="toggleUserActive(c)">
                      {{ c.active ? 'Désactiver' : 'Réactiver' }}
                    </button>
                  </td>
                </tr>
              }
            </tbody>
          </table>
        </div>
      }

      @if (tab() === 'SMTP') {
        <div class="card">
          <h3>Configuration SMTP — Serveur Mail Helpdesk Lab (Notifications Internes Uniquement)</h3>
          <p style="font-size: 12px; color: var(--text-muted); margin-top: 0;">
            Ce serveur SMTP expédie uniquement les notifications internes depuis le compte Helpdesk Lab :
            <strong>1) vers les Cadrants</strong> lors de l'arrivée d'un nouveau ticket client, et
            <strong>2) vers le Technicien assigné</strong> lors de l'affectation d'un ticket. Aucune option spécifique Exchange n'est requise.
          </p>
          <form (ngSubmit)="saveSmtp()">
            <div class="form-grid">
              <div class="field">
                <label>Hôte SMTP Lab *</label>
                <input type="text" name="smtpHost" [(ngModel)]="smtpForm.host" required placeholder="smtp.helpdesk.lab" />
              </div>
              <div class="field">
                <label>Port SMTP *</label>
                <input type="number" name="smtpPort" [(ngModel)]="smtpForm.port" required />
              </div>
              <div class="field">
                <label>Compte utilisateur SMTP</label>
                <input type="text" name="smtpUser" [(ngModel)]="smtpForm.username" placeholder="helpdesk@agora.lab" />
              </div>
              <div class="field">
                <label>Mot de passe SMTP {{ smtpHasPwd() ? '(déjà renseigné)' : '' }}</label>
                <input type="password" name="smtpPwd" [(ngModel)]="smtpForm.password" placeholder="Laisser vide pour conserver" />
              </div>
              <div class="field">
                <label>Adresse expéditeur (From) *</label>
                <input type="email" name="smtpFrom" [(ngModel)]="smtpForm.fromAddress" required />
              </div>
              <div class="field">
                <label>Nom affiché expéditeur *</label>
                <input type="text" name="smtpFromName" [(ngModel)]="smtpForm.fromName" required />
              </div>
            </div>
            <div style="display: flex; gap: 1.5rem; margin: 0.5rem 0 1rem 0; font-size: 13px;">
              <label><input type="checkbox" name="smtpEnabled" [(ngModel)]="smtpForm.enabled" /> Activer l'envoi SMTP réel</label>
              <label><input type="checkbox" name="smtpStarttls" [(ngModel)]="smtpForm.starttlsEnabled" /> STARTTLS</label>
              <label><input type="checkbox" name="smtpSsl" [(ngModel)]="smtpForm.sslEnabled" /> SSL/TLS</label>
            </div>
            <button type="submit" class="btn btn-primary">Enregistrer la configuration SMTP</button>
          </form>

          <div style="border-top: 1px solid var(--border); margin-top: 1rem; padding-top: 1rem; display: flex; gap: 0.5rem; align-items: flex-end; flex-wrap: wrap;">
            <div class="field" style="margin-bottom: 0; min-width: 280px;">
              <label>Destinataire interne pour e-mail de test</label>
              <input type="email" [(ngModel)]="testRecipient" placeholder="cadrant1@agora.local" />
            </div>
            <button type="button" class="btn btn-success" (click)="sendTestMail()">
              Tester l'envoi Mail Helpdesk Lab
            </button>
          </div>
        </div>

        <div class="card">
          <h3>Journal des notifications internes (File Outbox SMTP — {{ outbox().length }} derniers événements)</h3>
          <table class="data-table">
            <thead>
              <tr>
                <th>Date</th>
                <th>Type d'événement</th>
                <th>Destinataire interne</th>
                <th>Sujet</th>
                <th>Statut</th>
                <th>Tentatives / Détail</th>
              </tr>
            </thead>
            <tbody>
              @for (m of outbox(); track m.id) {
                <tr>
                  <td>{{ m.createdAt | date:'dd/MM HH:mm:ss' }}</td>
                  <td><code>{{ m.eventType }}</code></td>
                  <td>{{ m.recipientEmail }}</td>
                  <td>{{ m.subject }}</td>
                  <td><span class="badge badge-{{ m.status }}">{{ m.status }}</span></td>
                  <td>
                    {{ m.attempts }} tentative(s)
                    @if (m.lastError) {
                      <span style="color: var(--danger); font-size: 11px;"> — {{ m.lastError }}</span>
                    }
                  </td>
                </tr>
              } @empty {
                <tr>
                  <td colspan="6">Aucune notification dans le journal pour le moment.</td>
                </tr>
              }
            </tbody>
          </table>
        </div>
      }

      @if (tab() === 'PLACEHOLDERS') {
        <div class="alert alert-info">
          Ces panneaux de paramétrage sont volontairement vierges pour la présentation MVP, dans l'attente de la réunion de cadrage avec les Directeurs.
        </div>
        <div style="display: grid; grid-template-columns: repeat(auto-fit, minmax(360px, 1fr)); gap: 1rem;">
          @for (p of placeholders(); track p.key) {
            <div class="card" style="border-style: dashed;">
              <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 0.5rem;">
                <h3 style="margin: 0; font-size: 15px;">{{ p.title }}</h3>
                <span class="badge">{{ p.statusLabel }}</span>
              </div>
              <p style="font-size: 12px; color: var(--text-muted);">
                Paramètres prévus à définir avec la Direction :
              </p>
              <ul style="font-size: 12px; color: var(--text-muted); margin-bottom: 0;">
                @for (topic of p.plannedTopics; track topic) {
                  <li>{{ topic }}</li>
                }
              </ul>
            </div>
          }
        </div>
      }
    </div>
  `
})
export class AdminWorkspaceComponent implements OnInit {
  private readonly api = inject(ApiService);

  readonly tab = signal<'CLIENTS' | 'COLLABORATORS' | 'SMTP' | 'PLACEHOLDERS'>('CLIENTS');
  readonly orgs = signal<ClientOrgDto[]>([]);
  readonly clients = signal<UserAccountDto[]>([]);
  readonly collaborators = signal<UserAccountDto[]>([]);
  readonly outbox = signal<MailOutboxDto[]>([]);
  readonly placeholders = signal<PendingConfigPlaceholderDto[]>([]);
  readonly smtpHasPwd = signal(false);
  readonly feedback = signal<string | null>(null);
  readonly errorMsg = signal<string | null>(null);

  orgCode = '';
  orgName = '';
  orgEmail = '';
  orgPhone = '';

  clientOrgId = '';
  clientEmail = '';
  clientFirstName = '';
  clientLastName = '';
  clientPassword = '';

  collabFirstName = '';
  collabLastName = '';
  collabEmail = '';
  collabRole: Role = 'TECHNICIAN';
  collabPassword = '';

  smtpForm = {
    enabled: false,
    host: 'smtp.helpdesk.lab',
    port: 587,
    username: '',
    password: '',
    fromAddress: 'helpdesk@agora.lab',
    fromName: 'Agora Helpdesk Lab',
    starttlsEnabled: true,
    sslEnabled: false
  };
  testRecipient = 'cadrant1@agora.local';

  ngOnInit(): void {
    this.refreshAll();
  }

  refreshAll(): void {
    this.api.getClientOrgs().subscribe((list) => {
      this.orgs.set(list);
      if (list.length > 0 && !this.clientOrgId) {
        this.clientOrgId = list[0].id;
      }
    });
    this.api.getClients().subscribe((list) => this.clients.set(list));
    this.api.getCollaborators().subscribe((list) => this.collaborators.set(list));
    this.api.getSmtpConfig().subscribe((cfg: SmtpConfigDto) => {
      this.smtpForm = {
        enabled: cfg.enabled,
        host: cfg.host,
        port: cfg.port,
        username: cfg.username || '',
        password: '',
        fromAddress: cfg.fromAddress,
        fromName: cfg.fromName,
        starttlsEnabled: cfg.starttlsEnabled,
        sslEnabled: cfg.sslEnabled
      };
      this.smtpHasPwd.set(cfg.hasPassword);
    });
    this.api.getMailOutbox().subscribe((list) => this.outbox.set(list));
    this.api.getConfigPlaceholders().subscribe((list) => this.placeholders.set(list));
  }

  addClientOrg(): void {
    if (!this.orgCode.trim() || !this.orgName.trim()) return;
    this.clearNotices();
    this.api
      .createClientOrg({
        code: this.orgCode,
        name: this.orgName,
        contactEmail: this.orgEmail,
        phone: this.orgPhone
      })
      .subscribe({
        next: (org) => {
          this.orgCode = '';
          this.orgName = '';
          this.orgEmail = '';
          this.orgPhone = '';
          this.feedback.set(`Société cliente ${org.name} ajoutée.`);
          this.refreshAll();
        },
        error: (err) => this.errorMsg.set(err?.error?.detail || 'Erreur création société.')
      });
  }

  addClientUser(): void {
    if (!this.clientOrgId || !this.clientEmail.trim() || !this.clientPassword) return;
    this.clearNotices();
    this.api
      .createClientUser({
        clientOrgId: this.clientOrgId,
        email: this.clientEmail,
        firstName: this.clientFirstName,
        lastName: this.clientLastName,
        phone: '',
        password: this.clientPassword
      })
      .subscribe({
        next: (u) => {
          this.clientEmail = '';
          this.clientFirstName = '';
          this.clientLastName = '';
          this.clientPassword = '';
          this.feedback.set(`Compte client ${u.email} créé.`);
          this.refreshAll();
        },
        error: (err) => this.errorMsg.set(err?.error?.detail || 'Erreur création client.')
      });
  }

  addCollaborator(): void {
    if (!this.collabEmail.trim() || !this.collabPassword) return;
    this.clearNotices();
    const roles: Role[] =
      this.collabRole === 'DISPATCHER' ? ['DISPATCHER', 'TECHNICIAN'] : [this.collabRole];
    this.api
      .createCollaborator({
        email: this.collabEmail,
        firstName: this.collabFirstName,
        lastName: this.collabLastName,
        phone: '',
        roles,
        password: this.collabPassword
      })
      .subscribe({
        next: (u) => {
          this.collabEmail = '';
          this.collabFirstName = '';
          this.collabLastName = '';
          this.collabPassword = '';
          this.feedback.set(`Collaborateur ${u.fullName} (${u.roles.join(', ')}) ajouté.`);
          this.refreshAll();
        },
        error: (err) => this.errorMsg.set(err?.error?.detail || 'Erreur création collaborateur.')
      });
  }

  toggleUserActive(u: UserAccountDto): void {
    this.api.updateUserStatus(u.id, !u.active).subscribe(() => this.refreshAll());
  }

  saveSmtp(): void {
    this.clearNotices();
    this.api.saveSmtpConfig(this.smtpForm).subscribe({
      next: () => {
        this.feedback.set('Configuration SMTP du serveur Mail Helpdesk Lab enregistrée.');
        this.refreshAll();
      },
      error: (err) => this.errorMsg.set(err?.error?.detail || 'Erreur sauvegarde SMTP.')
    });
  }

  sendTestMail(): void {
    if (!this.testRecipient.trim()) return;
    this.clearNotices();
    this.api.testSmtpConfig(this.testRecipient).subscribe({
      next: (res) => {
        this.feedback.set(
          `Test SMTP enregistré dans l'Outbox (statut : ${res.status}).`
        );
        this.refreshAll();
      },
      error: (err) => this.errorMsg.set(err?.error?.detail || 'Échec du test SMTP.')
    });
  }

  private clearNotices(): void {
    this.feedback.set(null);
    this.errorMsg.set(null);
  }
}
