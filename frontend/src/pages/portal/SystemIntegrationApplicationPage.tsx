import { useEffect, useMemo, useRef, useState } from "react";
import { useMutation } from "@tanstack/react-query";
import { ApiRequestError } from "@/api/client";
import { LoadingSpinner } from "@/components/common/LoadingSpinner";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Textarea } from "@/components/ui/textarea";
import {
  submitSystemIntegrationApplication,
  testSystemIntegration,
  type SystemIntegrationTest,
  type SystemIntegrationConfig,
} from "@/api/system-applications";

const initialConfig: SystemIntegrationConfig = {
  systemName: "",
  description: "",
  baseUrl: "",
  embeddedBaseUrl: "",
  menuApiPath: "/api/portal/menus",
};
const labels: Record<string, string> = {
  URL_FORMAT: "URL 및 연동 설정",
  SERVER_CONNECT: "서버 연결",
  MENU_API: "메뉴 API 연결",
  MENU_RESPONSE: "메뉴 응답 구조",
  EXTERNAL_LOGIN: "외부 로그인 API",
};

export function SystemIntegrationApplicationPage() {
  const [config, setConfig] = useState(initialConfig);
  const [ssoRequired, setSsoRequired] = useState(true);
  const [testResult, setTestResult] = useState<SystemIntegrationTest | null>(
    null,
  );
  const testVersion = useRef(0);
  const [error, setError] = useState("");
  const [fieldErrors, setFieldErrors] = useState<
    Partial<Record<keyof SystemIntegrationConfig, string>>
  >({});
  const testMutation = useMutation({
    mutationFn: (vars: {
      config: SystemIntegrationConfig;
      ssoRequired: boolean;
    }) => testSystemIntegration(vars.config, vars.ssoRequired),
  });
  const submitMutation = useMutation({
    mutationFn: submitSystemIntegrationApplication,
  });
  useEffect(() => {
    if (!testResult?.expiresAt) return;
    const remaining = Date.parse(testResult.expiresAt) - Date.now();
    const timer = window.setTimeout(
      () => {
        setTestResult(null);
        setError(
          "테스트가 만료되었습니다. 전체 연결 테스트를 다시 실행해 주세요.",
        );
      },
      Math.max(0, remaining),
    );
    return () => window.clearTimeout(timer);
  }, [testResult]);
  const embeddedUrl = useMemo(() => {
    try {
      const url = new URL(config.embeddedBaseUrl);
      return ["http:", "https:"].includes(url.protocol) ? url.toString() : null;
    } catch {
      return null;
    }
  }, [config.embeddedBaseUrl]);
  const urlFormatSuccess = useMemo(
    () =>
      testResult?.steps.some(
        (step) => step.code === "URL_FORMAT" && step.status === "SUCCESS",
      ) ?? false,
    [testResult],
  );
  // SSO 미사용 시스템은 최초 등록 단계에서 메뉴 API 경로를 입력/검증하지 않는다.
  // (SSO 활성화 시점에 관리자가 별도로 입력 및 테스트한다.)
  const effectiveConfig = useMemo<SystemIntegrationConfig>(
    () => (ssoRequired ? config : { ...config, menuApiPath: undefined }),
    [config, ssoRequired],
  );
  const update = (key: keyof SystemIntegrationConfig, value: string) => {
    testVersion.current += 1;
    setConfig((old) => ({ ...old, [key]: value }));
    setFieldErrors((old) => ({ ...old, [key]: undefined }));
    setTestResult(null);
    setError("");
  };
  const updateSsoRequired = (required: boolean) => {
    if (required === ssoRequired) return;
    testVersion.current += 1;
    setSsoRequired(required);
    setFieldErrors({});
    setTestResult(null);
    setError("");
  };
  const baseFields: Array<[keyof SystemIntegrationConfig, string, string]> = [
    ["systemName", "시스템명", "외부 시스템 표시명"],
    ["baseUrl", "Backend API URL", "https://system.example.com"],
    [
      "embeddedBaseUrl",
      "Frontend 화면 URL",
      "https://system.example.com/embed",
    ],
  ];
  const fields = ssoRequired
    ? [
        ...baseFields,
        ["menuApiPath", "메뉴 API 경로", "/api/portal/menus"] as [
          keyof SystemIntegrationConfig,
          string,
          string,
        ],
      ]
    : baseFields;
  const applyServerFieldErrors = (e: unknown): boolean => {
    if (
      !(e instanceof ApiRequestError) ||
      e.code !== "VALIDATION_FAILED" ||
      !e.data ||
      typeof e.data !== "object"
    ) {
      return false;
    }
    const labels = Object.fromEntries(
      baseFields.concat(fields).map(([key, label]) => [key, label]),
    );
    const next: Record<string, string> = {};
    for (const path of Object.keys(e.data)) {
      const key = path.split(".").pop() ?? path;
      if (key === "menuApiPath") {
        next[key] =
          "메뉴 API 경로는 '/'로 시작하는 올바른 경로 형식으로 입력해 주세요.";
      } else if (key === "description") {
        next[key] = "시스템 설명은 2000자 이하로 입력해 주세요.";
      } else if (key in labels) {
        next[key] = `${labels[key]} 항목의 입력값(길이 또는 형식)을 확인해 주세요.`;
      }
    }
    if (Object.keys(next).length === 0) return false;
    setFieldErrors(next);
    setError("입력값을 확인해 주세요.");
    return true;
  };
  const runTest = async () => {
    const missing = Object.fromEntries(
      fields
        .filter(([key]) => !config[key]?.trim())
        .map(([key, label]) => [key, `${label} 항목을 입력해 주세요.`]),
    );
    setFieldErrors(missing);
    if (Object.keys(missing).length > 0) {
      setTestResult(null);
      setError("필수 항목을 입력해 주세요.");
      return;
    }
    const version = ++testVersion.current;
    setError("");
    setTestResult(null);
    try {
      const result = await testMutation.mutateAsync({
        config: effectiveConfig,
        ssoRequired,
      });
      if (version !== testVersion.current) return;
      setTestResult(result);
    } catch (e) {
      if (version !== testVersion.current) return;
      if (applyServerFieldErrors(e)) return;
      setError(
        e instanceof ApiRequestError
          ? e.message
          : "연동 테스트를 완료하지 못했습니다.",
      );
    }
  };
  const openScreenPreview = () => {
    if (!embeddedUrl) return;
    window.open(
      embeddedUrl,
      "systemIntegrationScreenPreview",
      "width=1024,height=768,noopener,noreferrer",
    );
  };
  const submit = async () => {
    if (!testResult?.success || !testResult.testId) return;
    try {
      await submitMutation.mutateAsync({
        testId: testResult.testId,
        config: effectiveConfig,
        ssoRequired,
      });
      setConfig(initialConfig);
      setSsoRequired(true);
      setTestResult(null);
    } catch (e) {
      if (applyServerFieldErrors(e)) return;
      setError(
        e instanceof ApiRequestError
          ? e.message
          : "신청을 제출하지 못했습니다.",
      );
    }
  };
  return (
    <div className="flex flex-col gap-4">
      <h1 className="text-xl font-semibold">시스템 등록 신청</h1>
      <div className="grid items-start gap-4 xl:grid-cols-2">
        <Card>
          <CardHeader>
            <CardTitle className="text-base">등록 정보</CardTitle>
          </CardHeader>
          <CardContent className="grid gap-4">
            {fields.map(([key, label, placeholder]) => (
              <div className="grid gap-2" key={key}>
                <Label htmlFor={`integration-${key}`}>{label}</Label>
                <Input
                  id={`integration-${key}`}
                  autoComplete="off"
                  value={config[key] ?? ""}
                  placeholder={placeholder}
                  aria-invalid={Boolean(fieldErrors[key])}
                  aria-describedby={
                    fieldErrors[key] ? `integration-${key}-error` : undefined
                  }
                  onChange={(e) => update(key, e.target.value)}
                />
                {fieldErrors[key] && (
                  <p
                    id={`integration-${key}-error`}
                    className="text-sm text-destructive"
                  >
                    {fieldErrors[key]}
                  </p>
                )}
              </div>
            ))}
            <div className="grid gap-2">
              <Label htmlFor="integration-description">시스템 설명</Label>
              <Textarea
                id="integration-description"
                value={config.description ?? ""}
                aria-invalid={Boolean(fieldErrors.description)}
                onChange={(e) => update("description", e.target.value)}
              />
              {fieldErrors.description && (
                <p className="text-sm text-destructive">
                  {fieldErrors.description}
                </p>
              )}
            </div>
            <div className="grid gap-2 rounded-md border p-3">
              <Label>자동 로그인 설정</Label>
              <label className="flex items-start gap-2 text-sm">
                <input
                  type="radio"
                  name="sso-required"
                  checked={ssoRequired}
                  onChange={() => updateSsoRequired(true)}
                />
                <span>
                  <span className="font-medium">자동 로그인 사용</span>
                  <p className="text-muted-foreground">
                    F-ONE 로그인 정보를 이용하여 연동 시스템에 자동
                    로그인합니다.
                  </p>
                </span>
              </label>
              <label className="flex items-start gap-2 text-sm">
                <input
                  type="radio"
                  name="sso-required"
                  checked={!ssoRequired}
                  onChange={() => updateSsoRequired(false)}
                />
                <span>
                  <span className="font-medium">자동 로그인 미사용</span>
                  <p className="text-muted-foreground">
                    연동 시스템에 접속 후 별도의 로그인이 필요할 수 있습니다.
                  </p>
                </span>
              </label>
            </div>
            <div className="flex flex-wrap gap-2">
              <Button onClick={runTest} disabled={testMutation.isPending}>
                {testMutation.isPending ? "테스트 중..." : "전체 연결 테스트"}
              </Button>
              <Button
                variant="outline"
                onClick={() => {
                  testVersion.current += 1;
                  setConfig(initialConfig);
                  setSsoRequired(true);
                  setTestResult(null);
                  setError("");
                  setFieldErrors({});
                }}
              >
                초기화
              </Button>
              <Button
                type="button"
                variant="outline"
                onClick={openScreenPreview}
                disabled={!urlFormatSuccess || !embeddedUrl}
              >
                화면 확인
              </Button>
              <Button
                onClick={submit}
                disabled={
                  !testResult?.success ||
                  !testResult.testId ||
                  submitMutation.isPending
                }
              >
                등록 신청
              </Button>
            </div>
            {error && (
              <p role="alert" className="text-sm text-destructive">
                {error}
              </p>
            )}
          </CardContent>
        </Card>
        <div className="flex flex-col gap-4">
          <Card>
            <CardHeader>
              <CardTitle className="text-base">실시간 테스트 결과</CardTitle>
            </CardHeader>
            <CardContent className="grid gap-3">
              {!testResult && !testMutation.isPending && (
                <p className="text-sm text-muted-foreground">
                  설정을 입력하고 전체 연결 테스트를 실행하세요.
                </p>
              )}
              {testMutation.isPending && (
                <LoadingSpinner
                  className="py-4"
                  label="외부 시스템 검사 중..."
                />
              )}
              {testResult?.steps.map((step) => (
                <div
                  key={step.code}
                  className="flex flex-wrap items-start justify-between gap-3 border-t py-2 text-sm"
                >
                  <div className="min-w-0 flex-1">
                    <p className="font-medium">
                      {labels[step.code] ?? step.code}
                    </p>
                    <p className="break-words text-muted-foreground">
                      {step.message}
                    </p>
                  </div>
                  <div className="flex items-center gap-2">
                    <Badge
                      variant={
                        step.status === "SUCCESS"
                          ? "default"
                          : step.status === "FAILED"
                            ? "destructive"
                            : "outline"
                      }
                    >
                      {step.status}
                    </Badge>
                    <span className="whitespace-nowrap text-xs text-muted-foreground">
                      {step.responseTimeMs}ms
                      {step.httpStatus ? ` · HTTP ${step.httpStatus}` : ""}
                    </span>
                  </div>
                </div>
              ))}
              {testResult?.expiresAt && (
                <p className="text-xs text-muted-foreground">
                  테스트 증명 만료:{" "}
                  {new Date(testResult.expiresAt).toLocaleTimeString("ko-KR")}.
                  입력 변경 시 무효화됩니다.
                </p>
              )}
            </CardContent>
          </Card>
        </div>
      </div>
    </div>
  );
}
