export type UserRole = 'USER' | 'ADMIN';

export interface AuthResponse {
  token: string;
  email: string;
  name?: string;
  role: UserRole;
}

export interface LoginRequest {
  email: string;
  password: string;
}

export interface RegisterRequest {
  name: string;
  email: string;
  password: string;
}

export interface GoogleAuthConfig {
  enabled: boolean;
  clientId: string | null;
}

export type JobLevel = 'ESTAGIO' | 'JUNIOR' | 'PLENO' | 'SENIOR' | 'OUTRO';
export type WorkMode = 'REMOTO' | 'HIBRIDO' | 'PRESENCIAL';
export type JobSourceType = 'EMAIL' | 'EXTERNAL_API';

export interface JobCard {
  id: string;
  title: string;
  company: string;
  location: string;
  workMode: WorkMode;
  level: JobLevel;
  sourceType: JobSourceType;
  sourceName?: string;
  applyUrl?: string;
  url?: string;
  description?: string;
  attributes?: Record<string, string>;
  matchScore: number;
  matchReason?: string;
  publishedAt?: string;
  spCapital?: boolean;
}

export interface JobDetails extends Omit<JobCard, 'matchScore' | 'attributes'> {
  score: number;
  adminMetadata?: Record<string, unknown>;
}

export interface JobFilterParams {
  saoPauloCapital?: boolean;
  remoteOnly?: boolean;
  levels?: JobLevel[];
  minScore?: number;
  search?: string;
}

export interface ResumeInfo {
  id?: string;
  fileName: string;
  contentType?: string;
  extractedText?: string | null;
  skillsSummary?: string | null;
  uploadedAt?: string;
}

export interface ExternalApiConfig {
  id?: string;
  name: string;
  baseUrl: string;
  authHeaderName?: string | null;
  additionalHeaderName?: string | null;
  additionalHeaderValue?: string;
  additionalHeaderValueConfigured?: boolean;
  authMode: 'NONE' | 'HEADER' | 'PATH' | 'QUERY';
  authParameterName?: string;
  requestMethod: 'GET' | 'POST';
  requestBody?: string | null;
  apiKey?: string;
  enabledForAllUsers: boolean;
  apiKeyConfigured?: boolean;
  maskedKey?: string;
  updatedAt?: string;
}

export interface ApiConnectionTestResponse {
  reachable: boolean;
  statusCode: number | null;
  jobsFound?: number | null;
  message: string;
  testedAt: string;
}

export type EmailAuthType = 'APP_PASSWORD' | 'OAUTH2';

export interface EmailConfig {
  id?: string;
  imapHost: string;
  imapPort: number;
  email: string;
  authType: EmailAuthType;
  credential?: string;
  active?: boolean;
  lastSyncAt?: string;
}

export interface AgentSuggestion {
  jobId: string;
  title: string;
  company: string;
  location: string;
  workMode: WorkMode;
  level: JobLevel;
  score: number;
  reason?: string;
  applyUrl?: string;
}

export interface AgentSummary {
  totalJobs: number;
  matchedJobsCount: number;
  averageScore: number;
  recommendations: AgentSuggestion[];
}

export interface AgentChatResponse {
  reply: string;
  totalJobs: number;
  matchedJobsCount: number;
  recommendations: AgentSuggestion[];
}
