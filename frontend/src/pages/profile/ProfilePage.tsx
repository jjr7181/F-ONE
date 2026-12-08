import { useState, type FormEvent } from "react";
import { useMutation, useQuery } from "@tanstack/react-query";
import { useNavigate } from "react-router-dom";
import { toast } from "sonner";
import { ApiRequestError } from "@/api/client";
import { getMyMenuAccess, changeMyPassword } from "@/api/me";
import { ErrorState } from "@/components/common/ErrorState";
import { LoadingSpinner } from "@/components/common/LoadingSpinner";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { useAuthStore } from "@/stores/authStore";

function ProfileInfoTab() {
  const user = useAuthStore((state) => state.user);
  if (!user) return null;

  const rows: Array<[string, string]> = [
    ["로그인 ID", user.loginId],
    ["표시 이름", user.displayName],
    ["이메일", user.email || "-"],
    ["역할", user.role === "ADMIN" ? "관리자" : "사용자"],
    ["상태", user.status === "ACTIVE" ? "활성" : "비활성"],
    ["가입일", new Date(user.createdAt).toLocaleString("ko-KR")],
  ];

  return (
    <Card>
      <CardContent className="divide-y py-0">
        {rows.map(([label, value]) => (
          <div
            key={label}
            className="flex items-center justify-between py-3 text-sm"
          >
            <span className="text-muted-foreground">{label}</span>
            <span className="font-medium">{value}</span>
          </div>
        ))}
      </CardContent>
    </Card>
  );
}

export function ProfilePage() {
  const navigate = useNavigate();
  const setUser = useAuthStore((state) => state.setUser);
  const accessQuery = useQuery({
    queryKey: ["me", "menu-authorizations"],
    queryFn: getMyMenuAccess,
  });
  const passwordMutation = useMutation({ mutationFn: changeMyPassword });
  const [currentPassword, setCurrentPassword] = useState("");
  const [newPassword, setNewPassword] = useState("");
  const [confirmPassword, setConfirmPassword] = useState("");
  const [passwordError, setPasswordError] = useState("");

  const submitPassword = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    setPasswordError("");
    if (newPassword !== confirmPassword) {
      setPasswordError("새 비밀번호 확인이 일치하지 않습니다.");
      return;
    }
    if (newPassword === currentPassword) {
      setPasswordError("새 비밀번호는 현재 비밀번호와 달라야 합니다.");
      return;
    }
    if (new TextEncoder().encode(newPassword).length > 72) {
      setPasswordError("비밀번호는 UTF-8 기준 72바이트 이내로 입력해 주세요.");
      return;
    }
    try {
      await passwordMutation.mutateAsync({ currentPassword, newPassword });
      setCurrentPassword("");
      setNewPassword("");
      setConfirmPassword("");
      setUser(null);
      toast.success(
        "비밀번호를 변경했습니다. 새 비밀번호로 다시 로그인해 주세요.",
      );
      navigate("/login", { replace: true });
    } catch (error) {
      setPasswordError(
        error instanceof ApiRequestError
          ? error.message
          : "비밀번호를 변경하지 못했습니다.",
      );
    }
  };

  const approvedAccess = (accessQuery.data ?? []).filter(
    (access) => access.status === "APPROVED",
  );
  const groupedAccess = approvedAccess.reduce<
    Record<string, (typeof accessQuery.data)[number][]>
  >((groups, access) => {
    (groups[access.systemId] ??= []).push(access);
    return groups;
  }, {});

  return (
    <div className="flex flex-col gap-4">
      <h1 className="text-xl font-semibold">계정 정보</h1>
      <div className="grid gap-4 md:grid-cols-2">
        <ProfileInfoTab />
        <Card>
          <CardHeader>
            <CardTitle>비밀번호 변경</CardTitle>
          </CardHeader>
          <CardContent>
            <form className="grid gap-4" onSubmit={submitPassword}>
              <div className="grid gap-2">
                <Label htmlFor="current-password">현재 비밀번호</Label>
                <Input
                  id="current-password"
                  type="password"
                  autoComplete="current-password"
                  value={currentPassword}
                  onChange={(event) => setCurrentPassword(event.target.value)}
                  required
                />
              </div>
              <div className="grid gap-2">
                <Label htmlFor="new-password">새 비밀번호</Label>
                <Input
                  id="new-password"
                  type="password"
                  autoComplete="new-password"
                  minLength={8}
                  maxLength={64}
                  value={newPassword}
                  onChange={(event) => setNewPassword(event.target.value)}
                  required
                />
              </div>
              <div className="grid gap-2">
                <Label htmlFor="confirm-password">새 비밀번호 확인</Label>
                <Input
                  id="confirm-password"
                  type="password"
                  autoComplete="new-password"
                  value={confirmPassword}
                  onChange={(event) => setConfirmPassword(event.target.value)}
                  required
                />
              </div>
              {passwordError && (
                <p role="alert" className="text-sm text-destructive">
                  {passwordError}
                </p>
              )}
              <Button
                type="submit"
                disabled={passwordMutation.isPending}
                className="w-fit"
              >
                {passwordMutation.isPending ? "변경 중..." : "비밀번호 변경"}
              </Button>
            </form>
          </CardContent>
        </Card>
      </div>
      <section
        className="flex flex-col gap-3"
        aria-labelledby="my-menu-access-heading"
      >
        <h2 id="my-menu-access-heading" className="text-lg font-semibold">
          보유 시스템·메뉴 권한
        </h2>
        {accessQuery.isLoading && (
          <LoadingSpinner className="py-8" label="권한 정보를 불러오는 중..." />
        )}
        {accessQuery.isError && (
          <ErrorState onRetry={() => accessQuery.refetch()} />
        )}
        {accessQuery.data && approvedAccess.length === 0 && (
          <p className="text-sm text-muted-foreground">
            보유 중인 메뉴 권한이 없습니다.
          </p>
        )}
        {Object.entries(groupedAccess).map(([systemId, accesses]) => (
          <Card key={systemId}>
            <CardHeader className="pb-3">
              <CardTitle>{accesses[0].systemName}</CardTitle>
            </CardHeader>
            <CardContent className="grid gap-3">
              {accesses.map((access) => (
                <div
                  key={`${access.systemId}-${access.menuCode}`}
                  className="flex flex-wrap items-center justify-between gap-3 border-t pt-3 text-sm"
                >
                  <div className="min-w-0">
                    <p className="font-medium">{access.menuName}</p>
                    <p className="break-all text-muted-foreground">
                      {access.menuCode} · {access.menuUrl}
                    </p>
                    {access.decisionReason && (
                      <p className="mt-1 text-muted-foreground">
                        처리 사유: {access.decisionReason}
                      </p>
                    )}
                  </div>
                  {access.grantedAt && (
                    <span className="text-muted-foreground">
                      승인{" "}
                      {new Date(access.grantedAt).toLocaleDateString("ko-KR")}
                    </span>
                  )}
                </div>
              ))}
            </CardContent>
          </Card>
        ))}
      </section>
    </div>
  );
}
