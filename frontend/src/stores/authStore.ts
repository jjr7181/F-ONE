import { create } from "zustand";
import type { UserView } from "@/types/auth";

interface AuthState {
  user: UserView | null;
  initialized: boolean;
  setUser: (user: UserView | null) => void;
  setInitialized: (initialized: boolean) => void;
}

export const useAuthStore = create<AuthState>((set) => ({
  user: null,
  initialized: false,
  setUser: (user) => set({ user }),
  setInitialized: (initialized) => set({ initialized }),
}));

export function useIsAdmin(): boolean {
  return useAuthStore((state) => state.user?.role === "ADMIN");
}
