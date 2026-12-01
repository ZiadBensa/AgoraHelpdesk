import { Component, OnInit, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ApiService } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import { InterventionDto, TicketDetailDto, TicketSummaryDto } from '../core/models';

@Component({
  standalone: true,
  selector: 'app-tech-workspace',
  imports: [CommonModule, FormsModule],
  template: `
    <div class="container">
      <div class="toolbar">
        <div>
          <h2 style="margin: 0;">Espace Technicien — Mes Tickets Assignés &amp; Interventions</h2>
          <div style="font-size: 12px; color: var(--text-muted);">
            Intervenant : {{ auth.currentUser()?.fullName }} ({{ auth.currentUser()?.email }})
          </div>
        </div>
        <button type="button" class="btn" (click)="loadAssigned()">Actualiser mes tickets</button>
      </div>

      @if (feedback()) {
        <div class="alert alert-info">{{ feedback() }}</div>
      }
      @if (errorMsg()) {
        <div class="alert alert-error">{{ errorMsg() }}</div>
      }

      <div class="card">
        <h3>File de mes tickets assignés ({{ tickets().length }})</h3>
        <table class="data-table">
          <thead>
            <tr>
              <th>Référence</th>
              <th>Client</th>
              <th>Titre</th>
              <th>Priorité</th>
              <th>Statut</th>
              <th>Assigné le</th>
              <th>Pilotage Intervention</th>
            </tr>
          </thead>
          <tbody>
            @for (t of tickets(); track t.id) {
              <tr>
                <td><strong>{{ t.reference }}</strong></td>
                <td>{{ t.clientOrgName }}</td>
                <td>{{ t.title }}</td>
                <td><span class="badge badge-{{ t.priority }}">{{ t.priority }}</span></td>
                <td><span class="badge badge-{{ t.status }}">{{ t.status }}</span></td>
                <td>{{ t.assignedAt | date:'dd/MM/yyyy HH:mm' }}</td>
                <td style="display: flex; gap: 0.35rem; flex-wrap: wrap;">
                  <button type="button" class="btn btn-primary" (click)="selectTicket(t.id)">
                    Ouvrir / Intervenir
                  </button>
                </td>
              </tr>
            } @empty {
              <tr>
                <td colspan="7">Aucun ticket ne vous est assigné actuellement.</td>
              </tr>
            }
          </tbody>
        </table>
      </div>

      @if (selectedTicket(); as detail) {
        <div class="card">
          <div class="toolbar">
            <div>
              <h3 style="margin: 0;">Intervention sur {{ detail.reference }} — {{ detail.title }}</h3>
              <div style="font-size: 12px; color: var(--text-muted);">
                Client : {{ detail.clientOrgName }} | Demandeur : {{ detail.requester.fullName }} | Statut ticket :
                <span class="badge badge-{{ detail.status }}">{{ detail.status }}</span>
              </div>
            </div>
            <button type="button" class="btn" (click)="selectedTicket.set(null)">Fermer</button>
          </div>

          <p style="background: var(--bg-subtle); padding: 0.75rem; border: 1px solid var(--border); white-space: pre-wrap;">
            {{ detail.description }}
          </p>

          <div class="card" style="background: var(--bg-subtle);">
            <h4>Contrôle d'intervention</h4>
            @if (activeIntervention(detail); as act) {
              <div style="margin-bottom: 0.75rem; font-size: 13px;">
                Intervention en cours (statut : <span class="badge badge-{{ act.status }}">{{ act.status }}</span>) —
                Débutée à {{ act.startedAt | date:'HH:mm:ss' }} —Sessions enregistrées : {{ act.sessions.length }}
              </div>
              <div style="display: flex; gap: 0.5rem; margin-bottom: 1rem;">
                @if (act.status === 'IN_PROGRESS') {
                  <button type="button" class="btn btn-warning" [disabled]="busy()" (click)="pause(act.id, detail.id)">
                    Mettre en pause l'intervention
                  </button>
                }
                @if (act.status === 'PAUSED') {
                  <button type="button" class="btn btn-success" [disabled]="busy()" (click)="resume(act.id, detail.id)">
                    Reprendre / Résumer l'intervention
                  </button>
                }
              </div>

              <form (ngSubmit)="complete(act.id, detail.id)" style="border-top: 1px solid var(--border); padding-top: 0.75rem;">
                <h4>Fin d'intervention — Compte rendu &amp; Détails supplémentaires</h4>
                <div class="field">
                  <label>Résumé des actions réalisées *</label>
                  <textarea name="summary" rows="3" [(ngModel)]="completionSummary" required placeholder="Décrivez le diagnostic et l'action corrective appliquée..."></textarea>
                </div>
                <div class="form-grid">
                  <div class="field">
                    <label>Mode d'intervention</label>
                    <select name="mode" [(ngModel)]="detailMode">
                      <option value="TELEMAINTENANCE">Télémaintenance / À distance</option>
                      <option value="SUR_SITE">Déplacement sur site client</option>
                      <option value="ATELIER">Retour atelier</option>
                    </select>
                  </div>
                  <div class="field">
                    <label>Cause racine identifiée</label>
                    <input type="text" name="rootCause" [(ngModel)]="detailRootCause" placeholder="Ex: Expiration certificat / Coupure fibre" />
                  </div>
                  <div class="field">
                    <label>Détails supplémentaires (extensible)</label>
                    <input type="text" name="extraNotes" [(ngModel)]="detailExtraNotes" placeholder="Réf. matériel, observations complémentaires..." />
                  </div>
                </div>
                <button type="submit" class="btn btn-success" [disabled]="busy()">
                  Clôturer l'intervention et passer le ticket en RESOLVED
                </button>
              </form>
            } @else {
              @if (detail.status !== 'RESOLVED' && detail.status !== 'CLOSED') {
                <button type="button" class="btn btn-primary" [disabled]="busy()" (click)="start(detail.id)">
                  Débuter l'intervention maintenant
                </button>
              } @else {
                <div style="font-size: 13px; color: var(--success); font-weight: 600;">
                  Ce ticket est résolu. Vous pouvez consulter les interventions clôturées ci-dessous ou démarrer une nouvelle intervention si nécessaire.
                </div>
              }
            }
          </div>

          @if (detail.interventions.length > 0) {
            <h4>Historique des interventions sur ce ticket</h4>
            <table class="data-table">
              <thead>
                <tr>
                  <th>Technicien</th>
                  <th>Statut</th>
                  <th>Début</th>
                  <th>Fin</th>
                  <th>Durée effective</th>
                  <th>Résumé &amp; Détails supplémentaires</th>
                </tr>
              </thead>
              <tbody>
                @for (iv of detail.interventions; track iv.id) {
                  <tr>
                    <td>{{ iv.technician.fullName }}</td>
                    <td><span class="badge badge-{{ iv.status }}">{{ iv.status }}</span></td>
                    <td>{{ iv.startedAt | date:'dd/MM HH:mm' }}</td>
                    <td>{{ iv.endedAt ? (iv.endedAt | date:'dd/MM HH:mm') : '-' }}</td>
                    <td>{{ iv.effectiveMinutes }} min</td>
                    <td>
                      <div><strong>{{ iv.summary || '-' }}</strong></div>
                      @if (iv.detailsJson) {
                        <div style="font-size: 11px; color: var(--text-muted);">Détails : <code>{{ iv.detailsJson }}</code></div>
                      }
                    </td>
                  </tr>
                }
              </tbody>
            </table>
          }
        </div>
      }
    </div>
  `
})
export class TechWorkspaceComponent implements OnInit {
  readonly auth = inject(AuthService);
  private readonly api = inject(ApiService);

  readonly tickets = signal<TicketSummaryDto[]>([]);
  readonly selectedTicket = signal<TicketDetailDto | null>(null);
  readonly feedback = signal<string | null>(null);
  readonly errorMsg = signal<string | null>(null);
  readonly busy = signal(false);

  completionSummary = '';
  detailMode = 'TELEMAINTENANCE';
  detailRootCause = '';
  detailExtraNotes = '';

  ngOnInit(): void {
    this.loadAssigned();
  }

  loadAssigned(): void {
    this.api.getTickets('ASSIGNED').subscribe((list) => this.tickets.set(list));
  }

  selectTicket(ticketId: string): void {
    this.api.getTicket(ticketId).subscribe((d) => this.selectedTicket.set(d));
  }

  activeIntervention(detail: TicketDetailDto): InterventionDto | null {
    return detail.interventions.find((i) => i.status === 'IN_PROGRESS' || i.status === 'PAUSED') ?? null;
  }

  start(ticketId: string): void {
    if (this.busy()) return;
    this.busy.set(true);
    this.errorMsg.set(null);
    this.api.startIntervention(ticketId).subscribe({
      next: () => {
        this.busy.set(false);
        this.feedback.set('Intervention débutée : chronométrage de session actif.');
        this.selectTicket(ticketId);
        this.loadAssigned();
      },
      error: (err) => {
        this.busy.set(false);
        this.errorMsg.set(err?.error?.detail || 'Erreur au démarrage.');
      }
    });
  }

  pause(interventionId: string, ticketId: string): void {
    if (this.busy()) return;
    this.busy.set(true);
    this.errorMsg.set(null);
    this.api.pauseIntervention(interventionId).subscribe({
      next: () => {
        this.busy.set(false);
        this.feedback.set('Intervention mise en pause.');
        this.selectTicket(ticketId);
        this.loadAssigned();
      },
      error: (err) => {
        this.busy.set(false);
        this.errorMsg.set(err?.error?.detail || 'Erreur lors de la mise en pause.');
      }
    });
  }

  resume(interventionId: string, ticketId: string): void {
    if (this.busy()) return;
    this.busy.set(true);
    this.errorMsg.set(null);
    this.api.resumeIntervention(interventionId).subscribe({
      next: () => {
        this.busy.set(false);
        this.feedback.set('Intervention reprise.');
        this.selectTicket(ticketId);
        this.loadAssigned();
      },
      error: (err) => {
        this.busy.set(false);
        this.errorMsg.set(err?.error?.detail || 'Erreur lors de la reprise.');
      }
    });
  }

  complete(interventionId: string, ticketId: string): void {
    if (this.busy() || !this.completionSummary.trim()) return;
    this.busy.set(true);
    this.errorMsg.set(null);
    const detailsPayload = JSON.stringify({
      mode: this.detailMode,
      rootCause: this.detailRootCause,
      extraNotes: this.detailExtraNotes
    });
    this.api.completeIntervention(interventionId, this.completionSummary, detailsPayload).subscribe({
      next: () => {
        this.busy.set(false);
        this.completionSummary = '';
        this.detailRootCause = '';
        this.detailExtraNotes = '';
        this.feedback.set('Intervention terminée et rapport enregistré. Ticket passé en RESOLVED.');
        this.selectTicket(ticketId);
        this.loadAssigned();
      },
      error: (err) => {
        this.busy.set(false);
        this.errorMsg.set(err?.error?.detail || 'Erreur lors de la clôture.');
      }
    });
  }
}
