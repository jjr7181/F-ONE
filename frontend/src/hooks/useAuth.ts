import { useEffect } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import {
  getCurrentUser,
  login as loginRequest,
  logout as logoutRequest,
} from "@/api/auth";
import { useTabStore } from "@/stores/tabStore";
import { useAuthStore } from "@/stores/authStore";

const CURRENT_USER_QUERY_KEY = ["auth", "currentUser"] as const;

export function useBootstrapAuth() {
  const setUser = useAuthStore((state) => state.setUser);
  const setInitialized = useAuthStore((state) => state.setInitialized);
  const initialized = useAuthStore((state) => state.initialized);

  const query = useQuery({
    queryKey: CURRENT_USER_QUERY_KEY,
    queryFn: getCurrentUser,
    retry: false,
  });

  useEffect(() => {
    if (query.isSuccess) {
      setUser(query.data);
      setInitialized(true);
    } else if (query.isError) {
      setUser(null);
      setInitialized(true);
    }
  }, [query.isSuccess, query.isError, query.data, setUser, setInitialized]);

  return { initialized };
}

export function useLoginMutation() {
  const queryClient = useQueryClient();
  const setUser = useAuthStore((state) => state.setUser);

  return useMutation({
    mutationFn: loginRequest,
    onSuccess: (data) => {
      setUser(data.user);
      queryClient.setQueryData(CURRENT_USER_QUERY_KEY, data.user);
    },
  });
}

export function useLogoutMutation() {
  const queryClient = useQueryClient();
  const setUser = useAuthStore((state) => state.setUser);

  return useMutation({
    mutationFn: logoutRequest,
    onSettled: () => {
      setUser(null);
      useTabStore.getState().reset();
      queryClient.clear();
    },
  });
}
