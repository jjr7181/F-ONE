export interface SystemView {
  systemId: string;
  systemName: string;
  description: string | null;
  baseUrl: string;
  embeddedBaseUrl: string;
  authApiUrl?: string | null;
  enabled: boolean;
  ssoRequired: boolean;
  createdAt: string;
  updatedAt: string;
}

export interface CreateSystemRequest {
  systemId: string;
  systemName: string;
  description?: string;
  baseUrl: string;
  embeddedBaseUrl: string;
  enabled?: boolean;
  ssoRequired?: boolean;
}

export interface UpdateSystemRequest {
  systemName?: string;
  description?: string;
  baseUrl?: string;
  embeddedBaseUrl?: string;
  enabled?: boolean;
}

export type MenuSyncStatus = "RUNNING" | "SUCCEEDED" | "FAILED";

export interface MenuSyncRunView {
  syncRunId: string;
  systemId: string;
  status: MenuSyncStatus;
  startedAt: string;
  finishedAt: string | null;
  menuCount: number;
  addedCount: number;
  updatedCount: number;
  deactivatedCount: number;
  errorCode: string | null;
  errorMessage: string | null;
}
