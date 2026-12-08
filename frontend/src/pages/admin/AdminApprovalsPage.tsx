import { useSearchParams } from "react-router-dom";
import { Tabs, TabsContent, TabsList, TabsTrigger } from "@/components/ui/tabs";
import { AdminRequestsPage } from "@/pages/admin/AdminRequestsPage";
import { AdminSystemApplicationsPage } from "@/pages/admin/AdminSystemApplicationsPage";

export function AdminApprovalsPage() {
  const [searchParams, setSearchParams] = useSearchParams();
  const tab = searchParams.get("tab") === "integration" ? "integration" : "menu";

  return (
    <div className="flex flex-col gap-4">
      <h1 className="text-xl font-semibold">신청 승인 관리</h1>
      <Tabs
        value={tab}
        onValueChange={(value) =>
          setSearchParams(value === "menu" ? {} : { tab: value }, { replace: true })
        }
      >
        <TabsList>
          <TabsTrigger value="menu">메뉴 권한 승인</TabsTrigger>
          <TabsTrigger value="integration">시스템 연동 승인</TabsTrigger>
        </TabsList>
        <TabsContent value="menu">
          <AdminRequestsPage />
        </TabsContent>
        <TabsContent value="integration">
          <AdminSystemApplicationsPage />
        </TabsContent>
      </Tabs>
    </div>
  );
}
