import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import {
  getMyShortcuts,
  saveMyShortcuts,
  type ShortcutItem,
  type ShortcutLayout,
} from "@/api/me";

export function useShortcuts() {
  return useQuery({
    queryKey: ["me", "shortcuts"],
    queryFn: getMyShortcuts,
  });
}

export function useSaveShortcutsMutation() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({
      shortcuts,
      layout,
    }: {
      shortcuts: ShortcutItem[];
      layout?: ShortcutLayout;
    }) => saveMyShortcuts(shortcuts, layout),
    onSuccess: (result) =>
      queryClient.setQueryData(["me", "shortcuts"], result),
  });
}
