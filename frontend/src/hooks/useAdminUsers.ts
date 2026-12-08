import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { createUser, getUser, getUsers, updateUser } from "@/api/admin/users";
import type { CreateUserRequest, UpdateUserRequest } from "@/types/admin-user";

export function useAdminUsers(page: number, size = 20) {
  return useQuery({
    queryKey: ["admin", "users", page, size],
    queryFn: () => getUsers(page, size),
  });
}

export function useAdminUser(userId: string | undefined) {
  return useQuery({
    queryKey: ["admin", "users", userId],
    queryFn: () => getUser(userId as string),
    enabled: Boolean(userId),
  });
}

export function useCreateUserMutation() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (payload: CreateUserRequest) => createUser(payload),
    onSuccess: () =>
      queryClient.invalidateQueries({ queryKey: ["admin", "users"] }),
  });
}

export function useUpdateUserMutation() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({
      userId,
      payload,
    }: {
      userId: string;
      payload: UpdateUserRequest;
    }) => updateUser(userId, payload),
    onSuccess: () =>
      queryClient.invalidateQueries({ queryKey: ["admin", "users"] }),
  });
}
