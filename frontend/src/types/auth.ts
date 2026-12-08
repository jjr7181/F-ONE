export type PortalRole = "USER" | "ADMIN";
export type UserStatus = "ACTIVE" | "INACTIVE";

export interface UserView {
  userId: string;
  loginId: string;
  displayName: string;
  email: string;
  role: PortalRole;
  status: UserStatus;
  createdAt: string;
  updatedAt: string;
}

export interface LoginRequest {
  loginId: string;
  password: string;
}
