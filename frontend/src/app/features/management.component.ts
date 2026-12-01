import { Component, OnInit, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ApiService } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import { MetricsOverviewDto, ProjectDto, TechnicianWorkloadDto, TicketSummaryDto } from '../core/models';

@Component({
  standalone: true,
  selector: 'app-management-workspace',
  imports: [CommonModule, FormsModule],
  template: `
    <div class="container">
      <div class="toolbar">
        <div>
          <h2 style="margin: 0;">Espace Direction &amp; Coordination Administrative</h2>
          <div style="font-size: 12px; color: var(--text-muted);">
            Connecté : {{ auth.currentUser()?.fullName }} ({{ auth.currentUser()?.roles?.join(', ') }})
          </div>
        </div>
        <button type="button" class="btn" (click)="loadAll()">Actualiser les données</button>
      </div>

      <div class="tabs">
        <button type="button" class="tab-btn" [class.active]="tab() === 'METRICS'" (click)="tab.set('METRICS')">
          1. Métriques de Performance &amp; Vue Globale Tickets
        </button>
        <button type="button" class="tab-btn" [class.active]="tab() === 'PROJECTS'" (click)="tab.set('PROJECTS')">
          2. Suivi des Projets ({{ projects().length }})
        </button>
      </div>

      @if (tab() === 'METRICS') {
        @if (metrics(); as m) {
          <div class="kpi-grid">
            <div class="kpi-box">
              <div class="kpi-label">Total Tickets</div>
              <div class="kpi-value">{{ m.totalTickets }}</div>
            </div>
            <div class="kpi-box" style="border-left-color: var(--warning);">
              <div class="kpi-label">En attente de cadrage (NEW)</div>
              <div class="kpi-value">{{ m.unassignedTickets }}</div>
            </div>
            <div class="kpi-box" style="border-left-color: var(--primary);">
              <div class="kpi-label">Assignés / En intervention</div>
              <div class="kpi-value">{{ m.inProgressTickets }}</div>
            </div>
            <div class="kpi-box" style="border-left-color: var(--danger);">
              <div class="kpi-label">Tickets Critiques</div>
              <div class="kpi-value">{{ m.criticalTickets }}</div>
            </div>
            <div class="kpi-box" style="border-left-color: var(--success);">
              <div class="kpi-label">Résolus / Clôturés</div>
              <div class="kpi-value">{{ m.resolvedTickets }}</div>
            </div>
          </div>
        }

        <div class="card">
          <h3>Répartition de la charge par Technicien</h3>
          <table class="data-table">
            <thead>
              <tr>
                <th>Collaborateur Technique</th>
                <th>Rôle Cadrant</th>
                <th>E-mail</th>
                <th>Tickets ouverts assignés</th>
              </tr>
            </thead>
            <tbody>
              @for (w of workloads(); track w.id) {
                <tr>
                  <td><strong>{{ w.fullName }}</strong></td>
                  <td>{{ w.isDispatcher ? 'Oui (Cadrant)' : 'Non' }}</td>
                  <td>{{ w.email }}</td>
                  <td><strong>{{ w.activeAssignedCount }}</strong></td>
                </tr>
              }
            </tbody>
          </table>
        </div>

        <div class="card">
          <h3>Vue intégrale de tous les tickets ({{ tickets().length }})</h3>
          <table class="data-table">
            <thead>
              <tr>
                <th>Référence</th>
                <th>Client</th>
                <th>Titre</th>
                <th>Catégorie</th>
                <th>Priorité</th>
                <th>Statut</th>
                <th>Demandeur</th>
                <th>Technicien assigné</th>
                <th>Créé le</th>
              </tr>
            </thead>
            <tbody>
              @for (t of tickets(); track t.id) {
                <tr>
                  <td><strong>{{ t.reference }}</strong></td>
                  <td>{{ t.clientOrgName }}</td>
                  <td>{{ t.title }}</td>
                  <td>{{ t.categoryLabel }}</td>
                  <td><span class="badge badge-{{ t.priority }}">{{ t.priority }}</span></td>
                  <td><span class="badge badge-{{ t.status }}">{{ t.status }}</span></td>
                  <td>{{ t.requester.fullName }}</td>
                  <td>{{ t.assignee?.fullName || 'Non assigné' }}</td>
                  <td>{{ t.createdAt | date:'dd/MM/yyyy HH:mm' }}</td>
                </tr>
              }
            </tbody>
          </table>
        </div>
      }

      @if (tab() === 'PROJECTS') {
        <div class="card">
          <h3>Nouveau Projet à suivre</h3>
          <form (ngSubmit)="addProject()">
            <div class="form-grid">
              <div class="field">
                <label>Code projet *</label>
                <input type="text" name="pCode" [(ngModel)]="pCode" required placeholder="PRJ-2026-03" />
              </div>
              <div class="field">
                <label>Intitulé du projet *</label>
                <input type="text" name="pName" [(ngModel)]="pName" required placeholder="Déploiement téléphonie IP" />
              </div>
              <div class="field">
                <label>Statut</label>
                <select name="pStatus" [(ngModel)]="pStatus">
                  <option value="PLANNED">PLANNED</option>
                  <option value="IN_PROGRESS">IN_PROGRESS</option>
                  <option value="ON_HOLD">ON_HOLD</option>
                  <option value="COMPLETED">COMPLETED</option>
                </select>
              </div>
              <div class="field">
                <label>Avancement (%)</label>
                <input type="number" name="pProgress" [(ngModel)]="pProgress" min="0" max="100" />
              </div>
            </div>
            <div class="field">
              <label>Description / Jalons (détails extensibles)</label>
              <textarea name="pDesc" rows="2" [(ngModel)]="pDescription"></textarea>
            </div>
            <button type="submit" class="btn btn-primary">Enregistrer le projet</button>
          </form>
        </div>

        <div class="card">
          <h3>Portefeuille de Suivi des Projets ({{ projects().length }})</h3>
          <table class="data-table">
            <thead>
              <tr>
                <th>Code</th>
                <th>Nom du projet</th>
                <th>Client rattaché</th>
                <th>Responsable</th>
                <th>Statut</th>
                <th>Avancement</th>
                <th>Échéance</th>
              </tr>
            </thead>
            <tbody>
              @for (p of projects(); track p.id) {
                <tr>
                  <td><strong>{{ p.code }}</strong></td>
                  <td>
                    <div><strong>{{ p.name }}</strong></div>
                    <div style="font-size: 12px; color: var(--text-muted);">{{ p.description }}</div>
                  </td>
                  <td>{{ p.clientOrgName }}</td>
                  <td>{{ p.ownerFullName }}</td>
                  <td><span class="badge badge-{{ p.status }}">{{ p.status }}</span></td>
                  <td><strong>{{ p.progressPct }} %</strong></td>
                  <td>{{ p.dueDate || '-' }}</td>
                </tr>
              }
            </tbody>
          </table>
        </div>
      }
    </div>
  `
})
export class ManagementWorkspaceComponent implements OnInit {
  readonly auth = inject(AuthService);
  private readonly api = inject(ApiService);

  readonly tab = signal<'METRICS' | 'PROJECTS'>('METRICS');
  readonly metrics = signal<MetricsOverviewDto | null>(null);
  readonly tickets = signal<TicketSummaryDto[]>([]);
  readonly workloads = signal<TechnicianWorkloadDto[]>([]);
  readonly projects = signal<ProjectDto[]>([]);

  pCode = '';
  pName = '';
  pDescription = '';
  pStatus = 'PLANNED';
  pProgress = 0;

  ngOnInit(): void {
    this.loadAll();
  }

  loadAll(): void {
    this.api.getMetrics().subscribe((m) => this.metrics.set(m));
    this.api.getTickets('ALL').subscribe((t) => this.tickets.set(t));
    this.api.getTechniciansWorkload().subscribe((w) => this.workloads.set(w));
    this.api.getProjects().subscribe((p) => this.projects.set(p));
  }

  addProject(): void {
    if (!this.pCode.trim() || !this.pName.trim()) return;
    this.api
      .createProject({
        code: this.pCode,
        name: this.pName,
        description: this.pDescription,
        status: this.pStatus,
        progressPct: this.pProgress,
        clientOrgId: null,
        startDate: null,
        dueDate: null
      })
      .subscribe(() => {
        this.pCode = '';
        this.pName = '';
        this.pDescription = '';
        this.pProgress = 0;
        this.loadAll();
      });
  }
}
