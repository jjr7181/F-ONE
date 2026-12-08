import {
  apiClient,
  unwrap,
  type ApiResponse,
  type PageResponse,
} from "@/api/client";

export interface SystemIntegrationConfig {
  /** 신규 신청에서는 서버가 자동 생성하므로 보내지 않습니다. */
  systemId?: string;
  systemName: string;
  description?: string;
  baseUrl: string;
  embeddedBaseUrl: string;
  /** SSO 미사용 시스템의 최초 등록 단계에서는 입력하지 않습니다. */
  menuApiPath?: string | null;
}

export interface IntegrationTestStep {
  code: string;
  status: "SUCCESS" | "FAILED" | "NOT_RUN";
  message: string;
  responseTimeMs: number;
  httpStatus: number | null;
}

export interface SystemIntegrationTest {
  success: boolean;
  testId: string | null;
  expiresAt: string | null;
  steps: IntegrationTestStep[];
}

export interface SystemIntegrationApplication {
  applicationId: string;
  applicantUserId: string;
  applicantLoginId: string;
  systemId: string;
  systemName: string;
  description: string | null;
  baseUrl: string;
  embeddedBaseUrl: string;
  menuApiPath: string | null;
  ssoRequired: boolean;
  status: "PENDING" | "APPROVED" | "REJECTED" | "CANCELLED";
  submittedAt: string;
  decidedAt: string | null;
  decidedBy: string | null;
  decisionReason: string | null;
  menuSyncStatus: string;
  menuSyncRunId: string | null;
  menuSyncError: string | null;
  requestMessage?: string | null;
}

export function testSystemIntegration(
  config: SystemIntegrationConfig,
  ssoRequired = true,
) {
  return unwrap(
    apiClient.post<ApiResponse<SystemIntegrationTest>>(
      "/api/v1/system-applications/test",
      { config, ssoRequired },
    ),
  );
}

export function submitSystemIntegrationApplication(payload: {
  testId: string;
  config: SystemIntegrationConfig;
  ssoRequired: boolean;
  requestMessage?: string;
}) {
  return unwrap(
    apiClient.post<ApiResponse<SystemIntegrationApplication>>(
      "/api/v1/system-applications",
      payload,
    ),
  );
}

export function getMySystemIntegrationApplications(page = 0, size = 20) {
  return unwrap(
    apiClient.get<ApiResponse<PageResponse<SystemIntegrationApplication>>>(
      "/api/v1/system-applications/me",
      { params: { page, size } },
    ),
  );
}

export function getSystemIntegrationApplications(
  status = "PENDING",
  page = 0,
  size = 20,
) {
  return unwrap(
    apiClient.get<ApiResponse<PageResponse<SystemIntegrationApplication>>>(
      "/api/v1/admin/system-applications",
      { params: { status, page, size } },
    ),
  );
}

export function approveSystemIntegrationApplication(applicationId: string) {
  return unwrap(
    apiClient.post<ApiResponse<SystemIntegrationApplication>>(
      `/api/v1/admin/system-applications/${applicationId}/approve`,
    ),
  );
}

export function rejectSystemIntegrationApplication(
  applicationId: string,
  reason: string,
) {
  return unwrap(
    apiClient.post<ApiResponse<SystemIntegrationApplication>>(
      `/api/v1/admin/system-applications/${applicationId}/reject`,
      { reason },
    ),
  );
}

export function cancelSystemIntegrationApplication(applicationId: string) {
  return unwrap(
    apiClient.post<ApiResponse<SystemIntegrationApplication>>(
      `/api/v1/system-applications/${applicationId}/cancel`,
    ),
  );
}
