import { Injectable, inject, signal } from '@angular/core';
import { HttpClient, HttpInterceptorFn } from '@angular/common/http';
import { Router } from '@angular/router';
import { tap } from 'rxjs';
import { AuthResponse, CurrentUserDto, Role } from './models';

const TOKEN_KEY = 'agora_mvp_jwt';
const USER_KEY = 'agora_mvp_user';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly router = inject(Router);

  readonly currentUser = signal<CurrentUserDto | null>(this.loadStoredUser());
  readonly accessToken = signal<string | null>(sessionStorage.getItem(TOKEN_KEY));

  login(identifier: string, password: string) {
    return this.http.post<AuthResponse>('/api/auth/login', { identifier, password }).pipe(
      tap((res) => {
        sessionStorage.setItem(TOKEN_KEY, res.accessToken);
        sessionStorage.setItem(USER_KEY, JSON.stringify(res.user));
        this.accessToken.set(res.accessToken);
        this.currentUser.set(res.user);
      })
    );
  }

  logout(): void {
    sessionStorage.removeItem(TOKEN_KEY);
    sessionStorage.removeItem(USER_KEY);
    this.accessToken.set(null);
    this.currentUser.set(null);
    this.router.navigateByUrl('/login');
  }

  hasRole(role: Role): boolean {
    const u = this.currentUser();
    if (!u) return false;
    if (role === 'TECHNICIAN' && u.roles.includes('DISPATCHER')) return true;
    return u.roles.includes(role);
  }

  defaultRouteForUser(user: CurrentUserDto | null = this.currentUser()): string {
    if (!user) return '/login';
    if (user.roles.includes('SUPER_ADMIN')) return '/admin';
    if (user.roles.includes('DISPATCHER')) return '/dispatch';
    if (user.roles.includes('TECHNICIAN')) return '/tech';
    if (user.roles.includes('COORDINATOR') || user.roles.includes('DIRECTOR')) return '/management';
    if (user.roles.includes('CLIENT')) return '/client';
    return '/login';
  }

  private loadStoredUser(): CurrentUserDto | null {
    const raw = sessionStorage.getItem(USER_KEY);
    if (!raw) return null;
    try {
      return JSON.parse(raw) as CurrentUserDto;
    } catch {
      return null;
    }
  }
}

export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const auth = inject(AuthService);
  const token = auth.accessToken();
  if (token && req.url.startsWith('/api') && !req.url.startsWith('/api/auth/login')) {
    req = req.clone({
      setHeaders: { Authorization: `Bearer ${token}` }
    });
  }
  return next(req);
};
