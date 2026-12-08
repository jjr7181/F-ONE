import { useQuery } from "@tanstack/react-query";
import { getMySystems } from "@/api/systems";
import { useAuthStore } from "@/stores/authStore";

export function useMySystems() {
  const isAuthenticated = useAuthStore((state) => state.user !== null);

  return useQuery({
    queryKey: ["systems", "mine"],
    queryFn: getMySystems,
    enabled: isAuthenticated,
    staleTime: 60_000,
  });
}
