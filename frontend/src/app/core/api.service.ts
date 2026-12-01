import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import {
  CategoryDto,
  ClientOrgDto,
  CommentDto,
  InterventionDto,
  MailOutboxDto,
  MetricsOverviewDto,
  PendingConfigPlaceholderDto,
  Priority,
  ProjectDto,
  Role,
  SmtpConfigDto,
  TechnicianWorkloadDto,
  TicketDetailDto,
  TicketSummaryDto,
  UserAccountDto
} from './models';

@Injectable({ providedIn: 'root' })
export class ApiService {
  private readonly http = inject(HttpClient);

  // Categories & Tickets
  getCategories() {
    return this.http.get<CategoryDto[]>('/api/categories');
  }

  getTickets(scope: 'AUTO' | 'ASSIGNED' | 'ALL' = 'AUTO') {
    return this.http.get<TicketSummaryDto[]>(`/api/tickets?scope=${scope}`);
  }

  getTicket(id: string) {
    return this.http.get<TicketDetailDto>(`/api/tickets/${id}`);
  }

  createTicket(payload: { title: string; description: string; categoryId: number; priority: Priority }) {
    return this.http.post<TicketDetailDto>('/api/tickets', payload);
  }

  assignTicket(ticketId: string, technicianId: string, version: number) {
    return this.http.put<TicketDetailDto>(`/api/tickets/${ticketId}/assignment`, { technicianId, version });
  }

  addComment(ticketId: string, content: string, internal = false) {
    return this.http.post<CommentDto>(`/api/tickets/${ticketId}/comments`, { content, internal });
  }

  getTechniciansWorkload() {
    return this.http.get<TechnicianWorkloadDto[]>('/api/dispatch/technicians');
  }

  // Interventions
  startIntervention(ticketId: string) {
    return this.http.post<InterventionDto>(`/api/tickets/${ticketId}/interventions/start`, {});
  }

  pauseIntervention(interventionId: string) {
    return this.http.post<InterventionDto>(`/api/interventions/${interventionId}/pause`, {});
  }

  resumeIntervention(interventionId: string) {
    return this.http.post<InterventionDto>(`/api/interventions/${interventionId}/resume`, {});
  }

  completeIntervention(interventionId: string, summary: string, detailsJson: string) {
    return this.http.post<InterventionDto>(`/api/interventions/${interventionId}/complete`, { summary, detailsJson });
  }

  // Management (Coordinator & Directors)
  getMetrics() {
    return this.http.get<MetricsOverviewDto>('/api/management/metrics');
  }

  getProjects() {
    return this.http.get<ProjectDto[]>('/api/management/projects');
  }

  createProject(payload: {
    code: string;
    name: string;
    description: string;
    status: string;
    progressPct: number;
    clientOrgId: string | null;
    startDate: string | null;
    dueDate: string | null;
  }) {
    return this.http.post<ProjectDto>('/api/management/projects', payload);
  }

  // Super Admin
  getClientOrgs() {
    return this.http.get<ClientOrgDto[]>('/api/admin/client-orgs');
  }

  createClientOrg(payload: { code: string; name: string; contactEmail: string; phone: string }) {
    return this.http.post<ClientOrgDto>('/api/admin/client-orgs', payload);
  }

  getClients() {
    return this.http.get<UserAccountDto[]>('/api/admin/clients');
  }

  createClientUser(payload: {
    email: string;
    firstName: string;
    lastName: string;
    phone: string;
    clientOrgId: string;
    password: string;
  }) {
    return this.http.post<UserAccountDto>('/api/admin/clients', payload);
  }

  getCollaborators() {
    return this.http.get<UserAccountDto[]>('/api/admin/collaborators');
  }

  createCollaborator(payload: {
    email: string;
    firstName: string;
    lastName: string;
    phone: string;
    roles: Role[];
    password: string;
  }) {
    return this.http.post<UserAccountDto>('/api/admin/collaborators', payload);
  }

  updateUserStatus(userId: string, active: boolean, roles?: Role[]) {
    return this.http.patch<UserAccountDto>(`/api/admin/users/${userId}`, { active, roles });
  }

  getSmtpConfig() {
    return this.http.get<SmtpConfigDto>('/api/admin/settings/smtp');
  }

  saveSmtpConfig(payload: {
    enabled: boolean;
    host: string;
    port: number;
    username: string;
    password?: string;
    fromAddress: string;
    fromName: string;
    starttlsEnabled: boolean;
    sslEnabled: boolean;
  }) {
    return this.http.put<SmtpConfigDto>('/api/admin/settings/smtp', payload);
  }

  testSmtpConfig(recipientEmail: string) {
    return this.http.post<MailOutboxDto>('/api/admin/settings/smtp/test', { recipientEmail });
  }

  getMailOutbox() {
    return this.http.get<MailOutboxDto[]>('/api/admin/settings/smtp/outbox');
  }

  getConfigPlaceholders() {
    return this.http.get<PendingConfigPlaceholderDto[]>('/api/admin/settings/placeholders');
  }
}
