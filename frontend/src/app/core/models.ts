export type Role =
  | 'SUPER_ADMIN'
  | 'CLIENT'
  | 'TECHNICIAN'
  | 'DISPATCHER'
  | 'COORDINATOR'
  | 'DIRECTOR';

export type TicketStatus =
  | 'NEW'
  | 'ASSIGNED'
  | 'IN_PROGRESS'
  | 'ON_HOLD'
  | 'RESOLVED'
  | 'CLOSED'
  | 'CANCELLED';

export type Priority = 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL';

export interface CurrentUserDto {
  id: string;
  fullName: string;
  firstName: string;
  lastName: string;
  email: string;
  authProvider: 'LOCAL' | 'AD_LDAP';
  roles: Role[];
  clientOrgId: string | null;
  clientOrgName: string | null;
}

export interface AuthResponse {
  accessToken: string;
  expiresInSeconds: number;
  user: CurrentUserDto;
}

export interface CategoryDto {
  id: number;
  code: string;
  label: string;
}

export interface UserLiteDto {
  id: string;
  fullName: string;
  email: string;
}

export interface TicketSummaryDto {
  id: string;
  reference: string;
  title: string;
  status: TicketStatus;
  priority: Priority;
  categoryLabel: string;
  clientOrgId: string;
  clientOrgName: string;
  requester: UserLiteDto;
  assignee: UserLiteDto | null;
  createdAt: string;
  assignedAt: string | null;
  resolvedAt: string | null;
  version: number;
}

export interface TicketEventDto {
  id: number;
  eventType: string;
  fromStatus: TicketStatus | null;
  toStatus: TicketStatus | null;
  note: string;
  actor: UserLiteDto | null;
  occurredAt: string;
}

export interface CommentDto {
  id: string;
  author: UserLiteDto;
  content: string;
  internal: boolean;
  createdAt: string;
}

export interface WorkSessionDto {
  id: number;
  startedAt: string;
  endedAt: string | null;
}

export interface InterventionDto {
  id: string;
  ticketId: string;
  technician: UserLiteDto;
  status: 'IN_PROGRESS' | 'PAUSED' | 'COMPLETED';
  startedAt: string;
  endedAt: string | null;
  effectiveMinutes: number;
  summary: string | null;
  detailsJson: string | null;
  sessions: WorkSessionDto[];
}

export interface TicketDetailDto {
  id: string;
  reference: string;
  title: string;
  description: string;
  status: TicketStatus;
  priority: Priority;
  category: CategoryDto;
  clientOrgId: string;
  clientOrgName: string;
  requester: UserLiteDto;
  assignee: UserLiteDto | null;
  createdAt: string;
  assignedAt: string | null;
  resolvedAt: string | null;
  version: number;
  events: TicketEventDto[];
  comments: CommentDto[];
  interventions: InterventionDto[];
}

export interface TechnicianWorkloadDto {
  id: string;
  fullName: string;
  email: string;
  isDispatcher: boolean;
  activeAssignedCount: number;
}

export interface ClientOrgDto {
  id: string;
  code: string;
  name: string;
  contactEmail: string;
  phone: string;
  active: boolean;
}

export interface UserAccountDto {
  id: string;
  email: string;
  firstName: string;
  lastName: string;
  fullName: string;
  phone: string;
  active: boolean;
  roles: Role[];
  clientOrgId: string | null;
  clientOrgName: string | null;
  lastLoginAt: string | null;
}

export interface SmtpConfigDto {
  enabled: boolean;
  host: string;
  port: number;
  username: string;
  hasPassword: boolean;
  fromAddress: string;
  fromName: string;
  starttlsEnabled: boolean;
  sslEnabled: boolean;
  updatedAt: string;
}

export interface MailOutboxDto {
  id: number;
  ticketId: string | null;
  eventType: string;
  recipientEmail: string;
  subject: string;
  status: 'PENDING' | 'SENT' | 'FAILED';
  attempts: number;
  lastError: string | null;
  createdAt: string;
  sentAt: string | null;
}

export interface PendingConfigPlaceholderDto {
  key: string;
  title: string;
  statusLabel: string;
  plannedTopics: string[];
}

export interface MetricsOverviewDto {
  totalTickets: number;
  unassignedTickets: number;
  inProgressTickets: number;
  onHoldTickets: number;
  resolvedTickets: number;
  criticalTickets: number;
  highPriorityTickets: number;
  byStatus: Record<string, number>;
  byPriority: Record<string, number>;
}

export interface ProjectDto {
  id: string;
  code: string;
  name: string;
  description: string;
  status: 'PLANNED' | 'IN_PROGRESS' | 'ON_HOLD' | 'COMPLETED';
  progressPct: number;
  clientOrgId: string | null;
  clientOrgName: string;
  ownerFullName: string;
  startDate: string | null;
  dueDate: string | null;
}
