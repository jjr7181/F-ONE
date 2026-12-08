import { useMutation } from "@tanstack/react-query";
import { createSsoHandoff, verifyMenuAccess } from "@/api/sso";

export function useSsoHandoffMutation() {
  return useMutation({
    mutationFn: ({
      systemId,
      menuCode,
    }: {
      systemId: string;
      menuCode: string;
    }) => createSsoHandoff(systemId, menuCode),
  });
}

export function useMenuAccessMutation() {
  return useMutation({
    mutationFn: ({
      systemId,
      menuCode,
    }: {
      systemId: string;
      menuCode: string;
    }) => verifyMenuAccess(systemId, menuCode),
  });
}
