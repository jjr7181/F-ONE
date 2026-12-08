import { useQuery } from "@tanstack/react-query";
import { getAllMenus } from "@/api/admin/menus";

export function useAdminAllMenus(page: number, size = 20) {
  return useQuery({
    queryKey: ["admin", "menus", page, size],
    queryFn: () => getAllMenus(page, size),
  });
}
