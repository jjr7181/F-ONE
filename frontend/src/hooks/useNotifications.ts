import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import {
  getMyNotifications,
  markNotificationAsRead,
} from "@/api/notifications";
import { useAuthStore } from "@/stores/authStore";

export function useMyNotifications(page = 0, size = 20) {
  const isAuthenticated = useAuthStore((state) => state.user !== null);

  return useQuery({
    queryKey: ["notifications", "mine", page, size],
    queryFn: () => getMyNotifications(page, size),
    enabled: isAuthenticated,
  });
}

export function useMarkNotificationReadMutation() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: markNotificationAsRead,
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ["notifications"] });
    },
  });
}
