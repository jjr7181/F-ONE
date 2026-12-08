export type MenuAuthRequestStatus =
  | "PENDING"
  | "APPROVED"
  | "REJECTED"
  | "CANCELLED"
  | "REVOKED";

export interface MenuAuthRequestView {
  requestId: string;
  userId: string;
  systemId: string;
  systemName?: string | null;
  menuCode: string;
  menuName?: string | null;
  status: MenuAuthRequestStatus;
  requestMessage: string | null;
  decisionReason: string | null;
  requestedAt: string;
  processedAt: string | null;
  processedBy: string | null;
}

export interface CreateMenuAuthRequest {
  systemId: string;
  menuCode: string;
  requestMessage?: string;
}

export interface CreateBatchMenuAuthRequest {
  systemId: string;
  menuCodes: string[];
  requestMessage?: string;
}

export interface BatchMenuAuthRequestView {
  systemId: string;
  requestedCount: number;
  requests: MenuAuthRequestView[];
}
