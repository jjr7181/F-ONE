import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { getMyHomeLayout, saveMyHomeLayout } from "@/api/me";

export function useHomeLayout() {
  return useQuery({
    queryKey: ["me", "home-layout"],
    queryFn: getMyHomeLayout,
  });
}

export function useSaveHomeLayoutMutation() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: saveMyHomeLayout,
    onSuccess: (layout) =>
      queryClient.setQueryData(["me", "home-layout"], layout),
  });
}
