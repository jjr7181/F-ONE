import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import {
  approveMenuRequest,
  getAdminMenuRequests,
  getPendingApprovalCount,
  getUserAuthorizations,
  rejectMenuRequest,
  revokeUserAuthorization,
} from "@/api/admin/permissions";
import type { MenuAuthRequestStatus } from "@/types/permission";

export const PENDING_COUNT_KEY = ["admin", "pending-count"] as const;

export function usePendingApprovalCount() {
  return useQuery({
    queryKey: PENDING_COUNT_KEY,
    queryFn: getPendingApprovalCount,
    refetchInterval: 60_000,
  });
}

export function useAdminMenuRequests(
  status: MenuAuthRequestStatus,
  page: number,
  size = 20,
) {
  return useQuery({
    queryKey: ["admin", "menu-requests", status, page, size],
    queryFn: () => getAdminMenuRequests(status, page, size),
  });
}

export function useUserAuthorizations(userId: string | undefined) {
  return useQuery({
    queryKey: ["admin", "menu-authorizations", userId],
    queryFn: () => getUserAuthorizations(userId as string),
    enabled: Boolean(userId),
  });
}

export function useApproveMenuRequestMutation() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({
      requestId,
      reason,
    }: {
      requestId: string;
      reason?: string;
    }) => approveMenuRequest(requestId, reason),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ["admin", "menu-requests"] });
      queryClient.invalidateQueries({ queryKey: PENDING_COUNT_KEY });
    },
  });
}

export function useRejectMenuRequestMutation() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({
      requestId,
      reason,
    }: {
      requestId: string;
      reason: string;
    }) => rejectMenuRequest(requestId, reason),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ["admin", "menu-requests"] });
      queryClient.invalidateQueries({ queryKey: PENDING_COUNT_KEY });
    },
  });
}

export function useRevokeUserAuthorizationMutation() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({
      userId,
      systemId,
      menuCode,
      reason,
    }: {
      userId: string;
      systemId: string;
      menuCode: string;
      reason: string;
    }) => revokeUserAuthorization(userId, systemId, menuCode, reason),
    onSuccess: (_, variables) =>
      queryClient.invalidateQueries({
        queryKey: ["admin", "menu-authorizations", variables.userId],
      }),
  });
}
