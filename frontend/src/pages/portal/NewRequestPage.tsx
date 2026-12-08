import { useMemo, useState } from "react";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { z } from "zod";
import {
  useRequestableMenus,
  useCreateBatchMenuRequestMutation,
} from "@/hooks/useRequests";
import { LoadingSpinner } from "@/components/common/LoadingSpinner";
import { ErrorState } from "@/components/common/ErrorState";
import { EmptyState } from "@/components/common/EmptyState";
import { Button } from "@/components/ui/button";
import { Label } from "@/components/ui/label";
import { Textarea } from "@/components/ui/textarea";
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from "@/components/ui/select";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { ApiRequestError } from "@/api/client";
import { toast } from "sonner";

const schema = z.object({
  requestMessage: z
    .string()
    .max(500, "신청 사유는 500자 이하로 입력해 주세요.")
    .optional(),
});

type FormValues = z.infer<typeof schema>;

export function NewRequestPage() {
  const { data: menus, isLoading, isError, refetch } = useRequestableMenus();
  const createRequest = useCreateBatchMenuRequestMutation();
  const [selectedSystemId, setSelectedSystemId] = useState("");
  const [selectedMenuCodes, setSelectedMenuCodes] = useState<string[]>([]);
  const [submitError, setSubmitError] = useState<string | null>(null);

  const {
    register,
    handleSubmit,
    reset,
    formState: { errors },
  } = useForm<FormValues>({ resolver: zodResolver(schema) });

  const requestableMenus = useMemo(
    () => (menus ?? []).filter((menu) => menu.active && menu.visible),
    [menus],
  );
  const systemIds = useMemo(
    () => [...new Set(requestableMenus.map((menu) => menu.systemId))],
    [requestableMenus],
  );
  const systemMenus = useMemo(
    () => requestableMenus.filter((menu) => menu.systemId === selectedSystemId),
    [requestableMenus, selectedSystemId],
  );

  const allSelected =
    systemMenus.length > 0 && selectedMenuCodes.length === systemMenus.length;

  const toggleMenu = (menuCode: string) => {
    setSelectedMenuCodes((current) =>
      current.includes(menuCode)
        ? current.filter((code) => code !== menuCode)
        : [...current, menuCode],
    );
  };

  const toggleAll = () => {
    setSelectedMenuCodes(
      allSelected ? [] : systemMenus.map((menu) => menu.menuCode),
    );
  };

  const onSubmit = handleSubmit((values) => {
    if (!selectedSystemId || selectedMenuCodes.length === 0) return;
    setSubmitError(null);
    createRequest.mutate(
      {
        systemId: selectedSystemId,
        menuCodes: selectedMenuCodes,
        requestMessage: values.requestMessage || undefined,
      },
      {
        onSuccess: (result) => {
          toast.success(`${result.requestedCount}개 메뉴 이용을 신청했습니다.`);
          setSelectedMenuCodes([]);
          reset();
        },
        onError: (error) => {
          setSubmitError(
            error instanceof ApiRequestError
              ? error.message
              : "신청에 실패했습니다.",
          );
        },
      },
    );
  });

  return (
    <div className="flex flex-col gap-4">
      <h1 className="text-xl font-semibold">메뉴 권한 신청</h1>

      {isLoading && (
        <LoadingSpinner
          className="py-12"
          label="신청 가능한 메뉴를 불러오는 중..."
        />
      )}
      {isError && <ErrorState onRetry={() => refetch()} />}

      {menus && requestableMenus.length === 0 && (
        <EmptyState message="신청 가능한 메뉴가 없습니다. 이미 모든 메뉴를 보유했거나 승인 대기 중입니다." />
      )}

      {menus && requestableMenus.length > 0 && (
        <Card className="max-w-xl">
          <CardHeader>
            <CardTitle className="text-base">신청서 작성</CardTitle>
          </CardHeader>
          <CardContent>
            <form className="flex flex-col gap-4" onSubmit={onSubmit}>
              <div className="flex flex-col gap-2">
                <Label>업무 시스템</Label>
                <Select
                  value={selectedSystemId}
                  onValueChange={(value) => {
                    setSelectedSystemId(value);
                    setSelectedMenuCodes([]);
                    setSubmitError(null);
                  }}
                >
                  <SelectTrigger>
                    <SelectValue placeholder="시스템을 선택하세요" />
                  </SelectTrigger>
                  <SelectContent>
                    {systemIds.map((systemId) => (
                      <SelectItem key={systemId} value={systemId}>
                        {systemId}
                      </SelectItem>
                    ))}
                  </SelectContent>
                </Select>
              </div>

              <div className="flex flex-col gap-2">
                <div className="flex items-center justify-between">
                  <Label>신청 메뉴</Label>
                  <Button
                    type="button"
                    variant="ghost"
                    size="sm"
                    onClick={toggleAll}
                  >
                    {allSelected ? "전체 해제" : "전체 선택"}
                  </Button>
                </div>
                <div className="max-h-64 overflow-y-auto rounded-md border p-3">
                  <div className="flex flex-col gap-2">
                    {systemMenus.map((menu) => (
                      <label
                        key={menu.menuCode}
                        className="flex items-start gap-2 text-sm"
                      >
                        <input
                          type="checkbox"
                          checked={selectedMenuCodes.includes(menu.menuCode)}
                          onChange={() => toggleMenu(menu.menuCode)}
                          className="mt-0.5"
                        />
                        <span>
                          <span className="font-medium">{menu.menuName}</span>
                          <span className="ml-2 text-xs text-muted-foreground">
                            {menu.menuCode}
                          </span>
                        </span>
                      </label>
                    ))}
                  </div>
                </div>
                <p className="text-xs text-muted-foreground">
                  {selectedMenuCodes.length}개 메뉴 선택됨
                </p>
              </div>

              <div className="flex flex-col gap-2">
                <Label htmlFor="requestMessage">신청 사유</Label>
                <Textarea
                  id="requestMessage"
                  rows={4}
                  {...register("requestMessage")}
                />
                {errors.requestMessage && (
                  <p className="text-sm text-destructive">
                    {errors.requestMessage.message}
                  </p>
                )}
              </div>

              {submitError && (
                <p className="text-sm text-destructive">{submitError}</p>
              )}

              <Button
                type="submit"
                disabled={
                  selectedMenuCodes.length === 0 || createRequest.isPending
                }
              >
                {createRequest.isPending ? "신청 중..." : "선택 메뉴 일괄 신청"}
              </Button>
            </form>
          </CardContent>
        </Card>
      )}
    </div>
  );
}
