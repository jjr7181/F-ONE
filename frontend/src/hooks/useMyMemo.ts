import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { getMyMemo, saveMyMemo } from "@/api/me";

export function useMyMemo() {
  return useQuery({ queryKey: ["me", "memo"], queryFn: getMyMemo });
}

export function useSaveMyMemoMutation() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: saveMyMemo,
    onSuccess: (memo) => queryClient.setQueryData(["me", "memo"], memo),
  });
}
