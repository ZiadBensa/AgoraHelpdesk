import { Component, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { AuthService } from '../core/auth.service';

@Component({
  standalone: true,
  selector: 'app-login',
  imports: [CommonModule, FormsModule],
  template: `
    <div style="min-height: 100vh; display: flex; align-items: center; justify-content: center; padding: 1.5rem;">
      <div style="width: 100%; max-width: 820px; display: grid; grid-template-columns: repeat(auto-fit, minmax(340px, 1fr)); gap: 1rem;">
        <div class="card" style="margin-bottom: 0;">
          <div style="border-bottom: 2px solid var(--primary); padding-bottom: 0.65rem; margin-bottom: 1rem;">
            <div style="font-size: 11px; font-weight: 700; text-transform: uppercase; color: var(--primary);">
              Portail Interne &amp; Clients
            </div>
            <h1 style="font-size: 20px; margin: 0.2rem 0 0 0;">AGORA HELPDESK</h1>
          </div>

          @if (errorMsg()) {
            <div class="alert alert-error">{{ errorMsg() }}</div>
          }

          <form (ngSubmit)="submit()">
            <div class="field">
              <label>Identifiant (E-mail professionnel)</label>
              <input type="text" name="identifier" [(ngModel)]="identifier" required autocomplete="username" />
            </div>
            <div class="field">
              <label>Mot de passe</label>
              <input type="password" name="password" [(ngModel)]="password" required autocomplete="current-password" />
            </div>
            <button type="submit" class="btn btn-primary" style="width: 100%; margin-top: 0.5rem;" [disabled]="loading()">
              {{ loading() ? 'Authentification...' : 'Se connecter' }}
            </button>
          </form>
        </div>

        <div class="card" style="margin-bottom: 0; background: var(--bg-subtle);">
          <h3 style="font-size: 14px; margin-bottom: 0.35rem;">Comptes de démonstration MVP</h3>
          <p style="font-size: 12px; color: var(--text-muted); margin-top: 0;">
            Cliquez sur une entité pour pré-remplir la connexion (mot de passe commun : <code>Agora2026!</code>) :
          </p>
          <table class="data-table" style="background: #fff;">
            <thead>
              <tr>
                <th>Entité / Rôle</th>
                <th>Identifiant</th>
                <th></th>
              </tr>
            </thead>
            <tbody>
              @for (acc of demoAccounts; track acc.email) {
                <tr>
                  <td><strong>{{ acc.label }}</strong></td>
                  <td><code>{{ acc.email }}</code></td>
                  <td>
                    <button type="button" class="btn" style="padding: 0.2rem 0.5rem; font-size: 11px;" [disabled]="loading()" (click)="quickFill(acc.email)">
                      Choisir
                    </button>
                  </td>
                </tr>
              }
            </tbody>
          </table>
        </div>
      </div>
    </div>
  `
})
export class LoginComponent {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  identifier = '';
  password = '';
  readonly loading = signal(false);
  readonly errorMsg = signal<string | null>(null);

  readonly demoAccounts = [
    { label: 'Client (ACME)', email: 'client@acme.fr' },
    { label: 'Technicien', email: 'tech1@agora.local' },
    { label: 'Cadrant 1 (Dispatcher + Tech)', email: 'cadrant1@agora.local' },
    { label: 'Cadrant 2 (Dispatcher + Tech)', email: 'cadrant2@agora.local' },
    { label: 'Coordinatrice Admin.', email: 'coordinatrice@agora.local' },
    { label: 'Directeur', email: 'directeur@agora.local' },
    { label: 'Super Admin', email: 'superadmin@agora.local' }
  ];

  quickFill(email: string): void {
    this.identifier = email;
    this.password = 'Agora2026!';
    this.submit();
  }

  submit(): void {
    if (this.loading() || !this.identifier || !this.password) return;
    this.loading.set(true);
    this.errorMsg.set(null);
    this.auth.login(this.identifier, this.password).subscribe({
      next: (res) => {
        this.loading.set(false);
        this.router.navigateByUrl(this.auth.defaultRouteForUser(res.user));
      },
      error: (err) => {
        this.loading.set(false);
        this.errorMsg.set(err?.error?.detail || 'Échec de connexion : vérifiez vos identifiants.');
      }
    });
  }
}
