import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import {
  cancelMenuRequest,
  createBatchMenuRequest,
  createMenuRequest,
  getMyMenuRequests,
  getRequestableMenus,
} from "@/api/requests";
import {
  cancelSystemIntegrationApplication,
  getMySystemIntegrationApplications,
} from "@/api/system-applications";
import { getMyApplicationSummary } from "@/api/me";

export function useRequestableMenus() {
  return useQuery({
    queryKey: ["menu-requests", "requestable"],
    queryFn: getRequestableMenus,
  });
}

export function useMyMenuRequests(page: number, size = 20) {
  return useQuery({
    queryKey: ["menu-requests", "mine", page, size],
    queryFn: () => getMyMenuRequests(page, size),
  });
}

export function useCreateMenuRequestMutation() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: createMenuRequest,
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ["menu-requests"] });
    },
  });
}

export function useCreateBatchMenuRequestMutation() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: createBatchMenuRequest,
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ["menu-requests"] });
    },
  });
}

export function useCancelMenuRequestMutation() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: cancelMenuRequest,
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ["menu-requests"] });
    },
  });
}

export function useMySystemIntegrationApplications(page: number, size = 20) {
  return useQuery({
    queryKey: ["system-applications", "mine", page, size],
    queryFn: () => getMySystemIntegrationApplications(page, size),
  });
}

export function useMyApplicationSummary() {
  return useQuery({
    queryKey: ["me", "application-summary"],
    queryFn: getMyApplicationSummary,
  });
}

export function useCancelSystemIntegrationApplicationMutation() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: cancelSystemIntegrationApplication,
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ["system-applications"] });
    },
  });
}
