import { useState } from "react";
import { useAdminAllMenus } from "@/hooks/useAdminMenus";
import { useAdminSystems } from "@/hooks/useAdminSystems";
import { LoadingSpinner } from "@/components/common/LoadingSpinner";
import { ErrorState } from "@/components/common/ErrorState";
import { EmptyState } from "@/components/common/EmptyState";
import { Pagination } from "@/components/common/Pagination";
import { Badge } from "@/components/ui/badge";
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from "@/components/ui/table";
import type { MenuView } from "@/types/menu";

// 같은 페이지 내에서 연속한 메뉴를 systemId 기준으로 묶어, 그룹의 첫 행에만
// 시스템명과 최근 연동 일자를 표시한다. 백엔드 응답이 systemId, menuCode 순으로
// 정렬되어 오므로 페이지 경계에 걸쳐 같은 시스템이 나뉘면 해당 페이지에서는
// 그룹 헤더가 다시 한 번 나타날 수 있다.
function groupBySystem(menus: MenuView[]) {
  const groups: { systemId: string; menus: MenuView[] }[] = [];
  for (const menu of menus) {
    const lastGroup = groups[groups.length - 1];
    if (lastGroup && lastGroup.systemId === menu.systemId) {
      lastGroup.menus.push(menu);
    } else {
      groups.push({ systemId: menu.systemId, menus: [menu] });
    }
  }
  return groups;
}

function latestSyncedAt(menus: MenuView[]) {
  return menus.reduce<string | null>((latest, menu) => {
    if (!latest) return menu.lastSyncedAt;
    return menu.lastSyncedAt > latest ? menu.lastSyncedAt : latest;
  }, null);
}

export function AdminMenusPage() {
  const [page, setPage] = useState(0);
  const { data, isLoading, isError, refetch } = useAdminAllMenus(page);
  const { data: systems } = useAdminSystems();
  const systemNameById = new Map(
    (systems ?? []).map((system) => [system.systemId, system.systemName]),
  );

  const groups = data ? groupBySystem(data.content) : [];

  return (
    <div className="flex flex-col gap-4">
      <p className="text-sm text-muted-foreground">
        메뉴는 각 시스템에서 동기화된 결과를 조회 전용으로 표시합니다. 메뉴
        등록/수정/삭제 API가 백엔드에 없어 직접 편집은 지원하지 않으며, 시스템
        관리 화면에서 동기화를 실행해 주세요.
      </p>

      {isLoading && (
        <LoadingSpinner className="py-12" label="메뉴 목록을 불러오는 중..." />
      )}
      {isError && <ErrorState onRetry={() => refetch()} />}
      {data && data.content.length === 0 && (
        <EmptyState message="동기화된 메뉴가 없습니다." />
      )}

      {data && data.content.length > 0 && (
        <>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>시스템</TableHead>
                <TableHead>최근 연동 일자</TableHead>
                <TableHead>메뉴 코드</TableHead>
                <TableHead>메뉴명</TableHead>
                <TableHead>URL</TableHead>
                <TableHead>순서</TableHead>
                <TableHead>상태</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {groups.map((group) => {
                const lastSyncedAt = latestSyncedAt(group.menus);
                return group.menus.map((menu, index) => (
                  <TableRow key={`${menu.systemId}-${menu.menuCode}`}>
                    {index === 0 ? (
                      <>
                        <TableCell
                          rowSpan={group.menus.length}
                          className="align-top font-medium"
                        >
                          {systemNameById.get(menu.systemId) ?? menu.systemId}
                        </TableCell>
                        <TableCell
                          rowSpan={group.menus.length}
                          className="align-top whitespace-nowrap"
                        >
                          {lastSyncedAt
                            ? new Date(lastSyncedAt).toLocaleString("ko-KR")
                            : "-"}
                        </TableCell>
                      </>
                    ) : null}
                    <TableCell>{menu.menuCode}</TableCell>
                    <TableCell>{menu.menuName}</TableCell>
                    <TableCell className="max-w-48 truncate">
                      {menu.menuUrl}
                    </TableCell>
                    <TableCell>{menu.sortOrder}</TableCell>
                    <TableCell className="flex gap-1">
                      <Badge variant={menu.active ? "default" : "outline"}>
                        {menu.active ? "활성" : "비활성"}
                      </Badge>
                      <Badge variant={menu.visible ? "secondary" : "outline"}>
                        {menu.visible ? "노출" : "숨김"}
                      </Badge>
                    </TableCell>
                  </TableRow>
                ));
              })}
            </TableBody>
          </Table>
          <Pagination
            page={data.page}
            totalPages={data.totalPages}
            onPageChange={setPage}
          />
        </>
      )}
    </div>
  );
}
