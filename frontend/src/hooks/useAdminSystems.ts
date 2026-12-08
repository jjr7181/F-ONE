import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import {
  createSystem,
  deleteSystem,
  getMenuSyncRuns,
  getSystemMenus,
  getSystems,
  triggerMenuSync,
  updateSystem,
} from "@/api/admin/systems";
import type {
  CreateSystemRequest,
  UpdateSystemRequest,
} from "@/types/admin-system";

export function useAdminSystems() {
  return useQuery({
    queryKey: ["admin", "systems"],
    queryFn: getSystems,
  });
}

export function useSystemMenus(
  systemId: string | undefined,
  page = 0,
  size = 20,
) {
  return useQuery({
    queryKey: ["admin", "systems", systemId, "menus", page, size],
    queryFn: () => getSystemMenus(systemId as string, page, size),
    enabled: Boolean(systemId),
  });
}

export function useMenuSyncRuns(systemId: string | undefined) {
  return useQuery({
    queryKey: ["admin", "systems", systemId, "menu-syncs"],
    queryFn: () => getMenuSyncRuns(systemId as string),
    enabled: Boolean(systemId),
  });
}

export function useCreateSystemMutation() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (payload: CreateSystemRequest) => createSystem(payload),
    onSuccess: () =>
      queryClient.invalidateQueries({ queryKey: ["admin", "systems"] }),
  });
}

export function useUpdateSystemMutation() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({
      systemId,
      payload,
    }: {
      systemId: string;
      payload: UpdateSystemRequest;
    }) => updateSystem(systemId, payload),
    onSuccess: () =>
      queryClient.invalidateQueries({ queryKey: ["admin", "systems"] }),
  });
}

export function useDeleteSystemMutation() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (systemId: string) => deleteSystem(systemId),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ["admin"] });
      queryClient.invalidateQueries({ queryKey: ["systems", "mine"] });
      queryClient.invalidateQueries({ queryKey: ["menus", "mine"] });
    },
  });
}

export function useTriggerMenuSyncMutation() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (systemId: string) => triggerMenuSync(systemId),
    onSuccess: (_, systemId) =>
      queryClient.invalidateQueries({
        queryKey: ["admin", "systems", systemId, "menu-syncs"],
      }),
  });
}
