import { inject } from '@angular/core';
import { CanActivateFn, Router, Routes } from '@angular/router';
import { AuthService } from './core/auth.service';
import { Role } from './core/models';
import { LoginComponent } from './features/login.component';
import { ClientWorkspaceComponent } from './features/client.component';
import { TechWorkspaceComponent } from './features/tech.component';
import { DispatchWorkspaceComponent } from './features/dispatch.component';
import { ManagementWorkspaceComponent } from './features/management.component';
import { AdminWorkspaceComponent } from './features/admin.component';

const requireRoles = (...allowed: Role[]): CanActivateFn => {
  return () => {
    const auth = inject(AuthService);
    const router = inject(Router);
    const user = auth.currentUser();
    if (!user) {
      return router.parseUrl('/login');
    }
    const ok = allowed.some((r) => auth.hasRole(r));
    return ok ? true : router.parseUrl(auth.defaultRouteForUser(user));
  };
};

export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'login' },
  { path: 'login', component: LoginComponent },
  {
    path: 'client',
    component: ClientWorkspaceComponent,
    canActivate: [requireRoles('CLIENT')]
  },
  {
    path: 'tech',
    component: TechWorkspaceComponent,
    canActivate: [requireRoles('TECHNICIAN', 'DISPATCHER')]
  },
  {
    path: 'dispatch',
    component: DispatchWorkspaceComponent,
    canActivate: [requireRoles('DISPATCHER')]
  },
  {
    path: 'management',
    component: ManagementWorkspaceComponent,
    canActivate: [requireRoles('COORDINATOR', 'DIRECTOR', 'SUPER_ADMIN')]
  },
  {
    path: 'admin',
    component: AdminWorkspaceComponent,
    canActivate: [requireRoles('SUPER_ADMIN')]
  },
  { path: '**', redirectTo: 'login' }
];
