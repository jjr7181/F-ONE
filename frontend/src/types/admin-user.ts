import type { PortalRole, UserStatus } from "@/types/auth";

export interface CreateUserRequest {
  loginId: string;
  displayName: string;
  email?: string;
  initialPassword: string;
  role?: PortalRole;
}

export interface UpdateUserRequest {
  displayName?: string;
  email?: string;
  role?: PortalRole;
  status?: UserStatus;
}
