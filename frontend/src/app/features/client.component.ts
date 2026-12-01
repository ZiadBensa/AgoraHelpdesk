import { Component, OnInit, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ApiService } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import { CategoryDto, Priority, TicketDetailDto, TicketSummaryDto } from '../core/models';

@Component({
  standalone: true,
  selector: 'app-client-workspace',
  imports: [CommonModule, FormsModule],
  template: `
    <div class="container">
      <div class="toolbar">
        <div>
          <h2 style="margin: 0;">Espace Client — {{ auth.currentUser()?.clientOrgName || 'Organisation' }}</h2>
          <div style="font-size: 12px; color: var(--text-muted);">
            Connecté en tant que {{ auth.currentUser()?.fullName }} ({{ auth.currentUser()?.email }})
          </div>
        </div>
        <div style="display: flex; gap: 0.5rem;">
          <button type="button" class="btn" [class.btn-primary]="mode() === 'CREATE'" (click)="switchMode('CREATE')">
            1. Créer un nouveau ticket
          </button>
          <button type="button" class="btn" [class.btn-primary]="mode() === 'LIST'" (click)="switchMode('LIST')">
            2. Consulter mes tickets créés ({{ tickets().length }})
          </button>
        </div>
      </div>

      @if (feedback()) {
        <div class="alert alert-info">{{ feedback() }}</div>
      }
      @if (errorMsg()) {
        <div class="alert alert-error">{{ errorMsg() }}</div>
      }

      @if (mode() === 'HOME') {
        <div style="display: grid; grid-template-columns: repeat(auto-fit, minmax(320px, 1fr)); gap: 1rem;">
          <div class="card">
            <h3>Option 1 — Créer un ticket</h3>
            <p style="color: var(--text-muted);">
              Déclarer un incident ou une demande d'intervention auprès des Cadrants Agora Helpdesk.
            </p>
            <button type="button" class="btn btn-primary" (click)="switchMode('CREATE')">
              Ouvrir le formulaire de création
            </button>
          </div>
          <div class="card">
            <h3>Option 2 — Consulter les tickets créés</h3>
            <p style="color: var(--text-muted);">
              Suivre l'état d'avancement, le technicien assigné et l'historique des tickets de votre organisation ({{ tickets().length }} tickets).
            </p>
            <button type="button" class="btn btn-primary" (click)="switchMode('LIST')">
              Accéder à la liste des tickets
            </button>
          </div>
        </div>
      }

      @if (mode() === 'CREATE') {
        <div class="card">
          <h3>Créer un nouveau ticket d'assistance</h3>
          <form (ngSubmit)="submitTicket()">
            <div class="form-grid">
              <div class="field">
                <label>Titre du ticket *</label>
                <input type="text" name="title" [(ngModel)]="newTitle" required maxlength="160" placeholder="Ex: Indisponibilité accès VPN site principal" />
              </div>
              <div class="field">
                <label>Catégorie *</label>
                <select name="categoryId" [(ngModel)]="newCategoryId" required>
                  @for (c of categories(); track c.id) {
                    <option [ngValue]="c.id">{{ c.label }}</option>
                  }
                </select>
              </div>
              <div class="field">
                <label>Niveau de priorité *</label>
                <select name="priority" [(ngModel)]="newPriority" required>
                  <option value="LOW">LOW — Basse</option>
                  <option value="MEDIUM">MEDIUM — Normale</option>
                  <option value="HIGH">HIGH — Haute</option>
                  <option value="CRITICAL">CRITICAL — Critique / Bloquant</option>
                </select>
              </div>
            </div>
            <div class="field">
              <label>Description détaillée de la demande / de l'incident *</label>
              <textarea name="description" rows="5" [(ngModel)]="newDescription" required placeholder="Précisez le périmètre impacté, les messages d'erreur constatés et les coordonnées du contact sur site."></textarea>
            </div>
            <div style="display: flex; gap: 0.5rem;">
              <button type="submit" class="btn btn-primary" [disabled]="submitting()">
                {{ submitting() ? 'Enregistrement...' : 'Soumettre le ticket (Notifie les Cadrants)' }}
              </button>
              <button type="button" class="btn" (click)="switchMode('LIST')">Annuler</button>
            </div>
          </form>
        </div>
      }

      @if (mode() === 'LIST') {
        <div class="card">
          <div class="toolbar">
            <h3 style="margin: 0;">Tickets créés</h3>
            <button type="button" class="btn" (click)="loadTickets()">Actualiser</button>
          </div>
          <table class="data-table">
            <thead>
              <tr>
                <th>Référence</th>
                <th>Titre</th>
                <th>Catégorie</th>
                <th>Priorité</th>
                <th>Statut</th>
                <th>Technicien assigné</th>
                <th>Créé le</th>
                <th>Action</th>
              </tr>
            </thead>
            <tbody>
              @for (t of tickets(); track t.id) {
                <tr>
                  <td><strong>{{ t.reference }}</strong></td>
                  <td>{{ t.title }}</td>
                  <td>{{ t.categoryLabel }}</td>
                  <td><span class="badge badge-{{ t.priority }}">{{ t.priority }}</span></td>
                  <td><span class="badge badge-{{ t.status }}">{{ t.status }}</span></td>
                  <td>{{ t.assignee?.fullName || 'En attente de cadrage' }}</td>
                  <td>{{ t.createdAt | date:'dd/MM/yyyy HH:mm' }}</td>
                  <td>
                    <button type="button" class="btn" (click)="openDetail(t.id)">Détails</button>
                  </td>
                </tr>
              } @empty {
                <tr>
                  <td colspan="8">Aucun ticket enregistré pour votre société.</td>
                </tr>
              }
            </tbody>
          </table>
        </div>
      }

      @if (selectedTicket(); as detail) {
        <div class="card">
          <div class="toolbar">
            <h3 style="margin: 0;">Fiche Ticket {{ detail.reference }} — {{ detail.title }}</h3>
            <button type="button" class="btn" (click)="selectedTicket.set(null)">Fermer la fiche</button>
          </div>
          <p style="white-space: pre-wrap; background: var(--bg-subtle); padding: 0.75rem; border: 1px solid var(--border);">
            {{ detail.description }}
          </p>
          <div style="display: grid; grid-template-columns: repeat(auto-fit, minmax(280px, 1fr)); gap: 1rem;">
            <div>
              <h4>Historique de traitement</h4>
              <ul style="padding-left: 1.2rem; font-size: 12px;">
                @for (ev of detail.events; track ev.id) {
                  <li>
                    <strong>{{ ev.occurredAt | date:'dd/MM HH:mm' }}</strong> — {{ ev.eventType }} : {{ ev.note }}
                  </li>
                }
              </ul>
            </div>
            <div>
              <h4>Échanges &amp; Commentaires</h4>
              @for (c of detail.comments; track c.id) {
                <div style="border: 1px solid var(--border); padding: 0.45rem 0.6rem; margin-bottom: 0.4rem; font-size: 12px;">
                  <strong>{{ c.author.fullName }}</strong> ({{ c.createdAt | date:'dd/MM HH:mm' }}) :
                  <div>{{ c.content }}</div>
                </div>
              }
              <form (ngSubmit)="postComment(detail.id)" style="margin-top: 0.5rem;">
                <div class="field">
                  <textarea name="commentText" rows="2" [(ngModel)]="commentText" placeholder="Ajouter une précision sur ce ticket..."></textarea>
                </div>
                <button type="submit" class="btn btn-primary">Envoyer le commentaire</button>
              </form>
            </div>
          </div>
        </div>
      }
    </div>
  `
})
export class ClientWorkspaceComponent implements OnInit {
  readonly auth = inject(AuthService);
  private readonly api = inject(ApiService);

  readonly mode = signal<'HOME' | 'CREATE' | 'LIST'>('HOME');
  readonly categories = signal<CategoryDto[]>([]);
  readonly tickets = signal<TicketSummaryDto[]>([]);
  readonly selectedTicket = signal<TicketDetailDto | null>(null);
  readonly feedback = signal<string | null>(null);
  readonly errorMsg = signal<string | null>(null);
  readonly submitting = signal(false);

  newTitle = '';
  newDescription = '';
  newCategoryId = 1;
  newPriority: Priority = 'MEDIUM';
  commentText = '';

  ngOnInit(): void {
    this.api.getCategories().subscribe((cats) => {
      this.categories.set(cats);
      if (cats.length > 0) this.newCategoryId = cats[0].id;
    });
    this.loadTickets();
  }

  switchMode(next: 'HOME' | 'CREATE' | 'LIST'): void {
    this.mode.set(next);
    this.feedback.set(null);
    this.errorMsg.set(null);
  }

  loadTickets(): void {
    this.api.getTickets('AUTO').subscribe((list) => this.tickets.set(list));
  }

  submitTicket(): void {
    if (this.submitting() || !this.newTitle.trim() || !this.newDescription.trim()) return;
    this.submitting.set(true);
    this.errorMsg.set(null);
    this.api
      .createTicket({
        title: this.newTitle,
        description: this.newDescription,
        categoryId: this.newCategoryId,
        priority: this.newPriority
      })
      .subscribe({
        next: (created) => {
          this.submitting.set(false);
          this.newTitle = '';
          this.newDescription = '';
          this.feedback.set(
            `Ticket ${created.reference} créé avec succès. Une notification interne a été enregistrée pour les Cadrants.`
          );
          this.loadTickets();
          this.mode.set('LIST');
          this.selectedTicket.set(created);
        },
        error: (err) => {
          this.submitting.set(false);
          this.errorMsg.set(err?.error?.detail || 'Erreur lors de la création du ticket.');
        }
      });
  }

  openDetail(id: string): void {
    this.api.getTicket(id).subscribe((d) => this.selectedTicket.set(d));
  }

  postComment(ticketId: string): void {
    if (!this.commentText.trim()) return;
    this.api.addComment(ticketId, this.commentText, false).subscribe(() => {
      this.commentText = '';
      this.openDetail(ticketId);
    });
  }
}
