import { Component, OnInit, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { ApiService } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import { TechnicianWorkloadDto, TicketSummaryDto } from '../core/models';

@Component({
  standalone: true,
  selector: 'app-dispatch-workspace',
  imports: [CommonModule, FormsModule, RouterLink],
  template: `
    <div class="container">
      <div class="toolbar">
        <div>
          <h2 style="margin: 0;">Espace Cadrant (Dispatcher) — Tous les Tickets Clients &amp; Affectations</h2>
          <div style="font-size: 12px; color: var(--text-muted);">
            Cadrant connecté : {{ auth.currentUser()?.fullName }} — Privilège : Vue intégrale tous clients + Affectation + Auto-affectation
          </div>
        </div>
        <div style="display: flex; gap: 0.5rem;">
          <a routerLink="/tech" class="btn btn-primary">Mes interventions techniques</a>
          <button type="button" class="btn" (click)="reloadAll()">Actualiser</button>
        </div>
      </div>

      @if (feedback()) {
        <div class="alert alert-info">{{ feedback() }}</div>
      }
      @if (errorMsg()) {
        <div class="alert alert-error">{{ errorMsg() }}</div>
      }

      <div class="card">
        <h3>Charge active des Techniciens &amp; Cadrants</h3>
        <div class="kpi-grid">
          @for (tech of technicians(); track tech.id) {
            <div class="kpi-box">
              <div class="kpi-label">
                {{ tech.fullName }} {{ tech.isDispatcher ? '(Cadrant)' : '' }}
              </div>
              <div class="kpi-value">{{ tech.activeAssignedCount }} ticket(s) actif(s)</div>
              <div style="font-size: 11px; color: var(--text-muted);">{{ tech.email }}</div>
            </div>
          }
        </div>
      </div>

      <div class="card">
        <div class="toolbar">
          <h3 style="margin: 0;">Tous les tickets de tous les clients ({{ tickets().length }})</h3>
          <div style="display: flex; gap: 0.5rem; align-items: center;">
            <label style="font-size: 12px; font-weight: 600;">Filtre statut :</label>
            <select [(ngModel)]="statusFilter" style="padding: 0.3rem 0.5rem;">
              <option value="ALL">Tous les statuts</option>
              <option value="NEW">NEW (Non affectés)</option>
              <option value="ASSIGNED">ASSIGNED</option>
              <option value="IN_PROGRESS">IN_PROGRESS</option>
              <option value="ON_HOLD">ON_HOLD</option>
              <option value="RESOLVED">RESOLVED</option>
            </select>
          </div>
        </div>

        <table class="data-table">
          <thead>
            <tr>
              <th>Référence</th>
              <th>Client</th>
              <th>Titre</th>
              <th>Catégorie</th>
              <th>Priorité</th>
              <th>Statut</th>
              <th>Assigné à</th>
              <th>Affecter / S'auto-affecter</th>
            </tr>
          </thead>
          <tbody>
            @for (t of filteredTickets(); track t.id) {
              <tr>
                <td><strong>{{ t.reference }}</strong></td>
                <td>{{ t.clientOrgName }}</td>
                <td>{{ t.title }}</td>
                <td>{{ t.categoryLabel }}</td>
                <td><span class="badge badge-{{ t.priority }}">{{ t.priority }}</span></td>
                <td><span class="badge badge-{{ t.status }}">{{ t.status }}</span></td>
                <td>{{ t.assignee?.fullName || 'Non assigné' }}</td>
                <td>
                  <div style="display: flex; gap: 0.35rem; align-items: center; flex-wrap: wrap;">
                    <select
                      [ngModel]="selectedTechByTicket[t.id] || t.assignee?.id || ''"
                      (ngModelChange)="selectedTechByTicket[t.id] = $event"
                      style="padding: 0.3rem; font-size: 12px;"
                    >
                      <option value="" disabled>-- Choisir technicien --</option>
                      @for (tech of technicians(); track tech.id) {
                        <option [value]="tech.id">
                          {{ tech.fullName }} ({{ tech.activeAssignedCount }})
                        </option>
                      }
                    </select>
                    <button
                      type="button"
                      class="btn btn-primary"
                      style="padding: 0.3rem 0.6rem; font-size: 12px;"
                      [disabled]="busyTicketId() === t.id"
                      (click)="assignSelected(t)"
                    >
                      Affecter
                    </button>
                    <button
                      type="button"
                      class="btn btn-success"
                      style="padding: 0.3rem 0.6rem; font-size: 12px;"
                      [disabled]="busyTicketId() === t.id"
                      (click)="selfAssign(t)"
                    >
                      M'auto-affecter
                    </button>
                  </div>
                </td>
              </tr>
            }
          </tbody>
        </table>
      </div>
    </div>
  `
})
export class DispatchWorkspaceComponent implements OnInit {
  readonly auth = inject(AuthService);
  private readonly api = inject(ApiService);

  readonly tickets = signal<TicketSummaryDto[]>([]);
  readonly technicians = signal<TechnicianWorkloadDto[]>([]);
  readonly feedback = signal<string | null>(null);
  readonly errorMsg = signal<string | null>(null);
  readonly busyTicketId = signal<string | null>(null);

  statusFilter = 'ALL';
  selectedTechByTicket: Record<string, string> = {};

  ngOnInit(): void {
    this.reloadAll();
  }

  reloadAll(): void {
    this.api.getTickets('ALL').subscribe((list) => this.tickets.set(list));
    this.api.getTechniciansWorkload().subscribe((list) => this.technicians.set(list));
  }

  filteredTickets(): TicketSummaryDto[] {
    const all = this.tickets();
    if (this.statusFilter === 'ALL') return all;
    return all.filter((t) => t.status === this.statusFilter);
  }

  assignSelected(ticket: TicketSummaryDto): void {
    const targetId = this.selectedTechByTicket[ticket.id] || ticket.assignee?.id;
    if (!targetId) return;
    this.performAssign(ticket, targetId);
  }

  selfAssign(ticket: TicketSummaryDto): void {
    const myId = this.auth.currentUser()?.id;
    if (!myId) return;
    this.performAssign(ticket, myId);
  }

  private performAssign(ticket: TicketSummaryDto, technicianId: string): void {
    if (this.busyTicketId() === ticket.id) return;
    this.busyTicketId.set(ticket.id);
    this.feedback.set(null);
    this.errorMsg.set(null);
    this.api.assignTicket(ticket.id, technicianId, ticket.version).subscribe({
      next: (updated) => {
        this.busyTicketId.set(null);
        this.feedback.set(
          `Ticket ${updated.reference} affecté à ${updated.assignee?.fullName}. Notification mail interne enregistrée.`
        );
        this.reloadAll();
      },
      error: (err) => {
        this.busyTicketId.set(null);
        this.errorMsg.set(err?.error?.detail || "Erreur lors de l'affectation.");
        this.reloadAll();
      }
    });
  }
}
