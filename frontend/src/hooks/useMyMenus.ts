import { useQuery } from "@tanstack/react-query";
import { getMyMenus } from "@/api/menus";
import { useAuthStore } from "@/stores/authStore";

export function useMyMenus() {
  const isAuthenticated = useAuthStore((state) => state.user !== null);

  return useQuery({
    queryKey: ["menus", "mine"],
    queryFn: getMyMenus,
    enabled: isAuthenticated,
    staleTime: 60_000,
  });
}
