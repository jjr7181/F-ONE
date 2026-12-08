import { ApiRequestError } from "@/api/client";
import { beforeEach, describe, expect, it, vi } from "vitest";
import { fireEvent, render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { SystemIntegrationApplicationPage } from "./SystemIntegrationApplicationPage";
import {
  submitSystemIntegrationApplication,
  testSystemIntegration,
} from "@/api/system-applications";

vi.mock("@/api/system-applications", () => ({
  submitSystemIntegrationApplication: vi.fn(),
  testSystemIntegration: vi.fn(),
}));

const urlStep = {
  code: "URL_FORMAT",
  status: "SUCCESS" as const,
  message: "URL 확인",
  responseTimeMs: 0,
  httpStatus: null,
};

function renderPage() {
  const client = new QueryClient({
    defaultOptions: { queries: { retry: false }, mutations: { retry: false } },
  });
  return render(
    <QueryClientProvider client={client}>
      <SystemIntegrationApplicationPage />
    </QueryClientProvider>,
  );
}

async function enterUrls() {
  fireEvent.change(screen.getByLabelText("시스템명"), {
    target: { value: "업무 시스템" },
  });
  fireEvent.change(screen.getByLabelText("Backend API URL"), {
    target: { value: "https://example.com" },
  });
  fireEvent.change(screen.getByLabelText("Frontend 화면 URL"), {
    target: { value: "https://example.com/embed" },
  });
  await userEvent.click(
    screen.getByRole("button", { name: "전체 연결 테스트" }),
  );
}

beforeEach(() => {
  vi.resetAllMocks();
  vi.mocked(testSystemIntegration).mockResolvedValue({
    success: true,
    testId: "proof",
    expiresAt: null,
    steps: [urlStep],
  });
});

describe("SystemIntegrationApplicationPage", () => {
  it("필수 값이 비어 있으면 테스트를 호출하지 않고 항목별 입력 안내를 표시한다", async () => {
    renderPage();
    fireEvent.change(screen.getByLabelText("Backend API URL"), {
      target: { value: "https://example.com" },
    });
    await userEvent.click(
      screen.getByRole("button", { name: "전체 연결 테스트" }),
    );

    expect(testSystemIntegration).not.toHaveBeenCalled();
    expect(screen.getByRole("alert")).toHaveTextContent(
      "필수 항목을 입력해 주세요.",
    );
    expect(screen.getByText("시스템명 항목을 입력해 주세요.")).toBeInTheDocument();
    expect(
      screen.getByText("Frontend 화면 URL 항목을 입력해 주세요."),
    ).toBeInTheDocument();
    expect(
      screen.queryByText("Backend API URL 항목을 입력해 주세요."),
    ).not.toBeInTheDocument();
    expect(screen.getByLabelText("시스템명")).toHaveAttribute(
      "aria-invalid",
      "true",
    );

    fireEvent.change(screen.getByLabelText("시스템명"), {
      target: { value: "업무 시스템" },
    });
    expect(
      screen.queryByText("시스템명 항목을 입력해 주세요."),
    ).not.toBeInTheDocument();
  });

  it("서버 검증 오류의 필드별 내용을 해당 입력칸 아래에 표시한다", async () => {
    vi.mocked(testSystemIntegration).mockRejectedValue(
      new ApiRequestError("VALIDATION_FAILED", "요청값 검증에 실패했습니다.", 400, {
        "config.menuApiPath": "must match",
        "config.systemName": "size must be between 0 and 100",
      }),
    );
    renderPage();
    await enterUrls();
    await userEvent.click(
      screen.getByRole("button", { name: "전체 연결 테스트" }),
    );

    expect(await screen.findByRole("alert")).toHaveTextContent(
      "입력값을 확인해 주세요.",
    );
    expect(screen.getByText(/메뉴 API 경로는 '\/'로 시작/)).toBeInTheDocument();
    expect(screen.getByText(/시스템명 항목의 입력값/)).toBeInTheDocument();
  });

  it("submits as soon as the full connection test succeeds", async () => {
    vi.mocked(testSystemIntegration).mockResolvedValue({
      success: true,
      testId: "proof",
      expiresAt: null,
      steps: [urlStep],
    });
    vi.mocked(submitSystemIntegrationApplication).mockImplementation(
      () => new Promise(() => {}),
    );
    renderPage();
    await userEvent.click(
      screen.getByRole("radio", { name: /자동 로그인 미사용/ }),
    );
    await enterUrls();
    await userEvent.click(screen.getByRole("button", { name: "등록 신청" }));
    const payload =
      vi.mocked(submitSystemIntegrationApplication).mock.calls[0][0];
    expect(payload).toEqual(
      expect.objectContaining({ testId: "proof", ssoRequired: false }),
    );
    expect(payload).not.toHaveProperty("requestMessage");
  });

  it("does not show an application reason field", () => {
    renderPage();
    expect(screen.queryByLabelText("신청 사유")).not.toBeInTheDocument();
  });

  it("runs the external login check as part of the full connection test", async () => {
    vi.mocked(testSystemIntegration).mockResolvedValue({
      success: true,
      testId: "proof",
      expiresAt: null,
      steps: [
        urlStep,
        {
          code: "EXTERNAL_LOGIN",
          status: "SUCCESS",
          message: "외부 시스템이 로그인 요청을 승인했습니다.",
          responseTimeMs: 1,
          httpStatus: 200,
        },
      ],
    });
    vi.mocked(submitSystemIntegrationApplication).mockImplementation(
      () => new Promise(() => {}),
    );
    renderPage();
    await enterUrls();
    expect(
      await screen.findByText("외부 시스템이 로그인 요청을 승인했습니다."),
    ).toBeInTheDocument();
    expect(
      screen.queryByRole("button", { name: "SSO 테스트" }),
    ).not.toBeInTheDocument();
    expect(screen.getByRole("button", { name: "등록 신청" })).toBeEnabled();
    await userEvent.click(screen.getByRole("button", { name: "등록 신청" }));
    expect(
      vi.mocked(submitSystemIntegrationApplication).mock.calls[0][0],
    ).toEqual(
      expect.objectContaining({ testId: "proof", ssoRequired: true }),
    );
  });

  it("does not allow submission when the integrated external login check fails", async () => {
    vi.mocked(testSystemIntegration).mockResolvedValue({
      success: false,
      testId: null,
      expiresAt: null,
      steps: [
        urlStep,
        {
          code: "EXTERNAL_LOGIN",
          status: "FAILED",
          message: "외부 시스템이 로그인 요청을 승인하지 않았습니다.",
          responseTimeMs: 1,
          httpStatus: null,
        },
      ],
    });
    renderPage();
    await enterUrls();
    expect(
      await screen.findByText("외부 시스템이 로그인 요청을 승인하지 않았습니다."),
    ).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "등록 신청" })).toBeDisabled();
  });

  it("skips the external login check when SSO is not selected", async () => {
    renderPage();
    await userEvent.click(
      screen.getByRole("radio", { name: /자동 로그인 미사용/ }),
    );
    expect(
      screen.queryByRole("button", { name: "SSO 테스트" }),
    ).not.toBeInTheDocument();
    await enterUrls();
    expect(testSystemIntegration).toHaveBeenCalledWith(
      expect.objectContaining({ menuApiPath: undefined }),
      false,
    );
  });

  it("keeps the screen preview button disabled for an invalid URL", async () => {
    vi.mocked(testSystemIntegration).mockResolvedValue({
      success: false,
      testId: null,
      expiresAt: null,
      steps: [{ ...urlStep, status: "FAILED", message: "잘못된 URL" }],
    });
    renderPage();
    await enterUrls();
    expect(await screen.findByText("잘못된 URL")).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "화면 확인" })).toBeDisabled();
    expect(screen.getByRole("button", { name: "등록 신청" })).toBeDisabled();
  });

  it("enables the screen preview button once URL_FORMAT succeeds and opens a popup window", async () => {
    const openSpy = vi
      .spyOn(window, "open")
      .mockImplementation(() => null);
    vi.mocked(testSystemIntegration).mockResolvedValue({
      success: false,
      testId: null,
      expiresAt: null,
      steps: [
        urlStep,
        {
          code: "MENU_API",
          status: "FAILED",
          message: "연결 실패",
          responseTimeMs: 1,
          httpStatus: 403,
        },
      ],
    });
    renderPage();
    await enterUrls();
    const previewButton = await screen.findByRole("button", {
      name: "화면 확인",
    });
    expect(previewButton).toBeEnabled();
    expect(screen.getByRole("button", { name: "등록 신청" })).toBeDisabled();
    await userEvent.click(previewButton);
    expect(openSpy).toHaveBeenCalledWith(
      "https://example.com/embed",
      "systemIntegrationScreenPreview",
      "width=1024,height=768,noopener,noreferrer",
    );
    openSpy.mockRestore();
  });

  it("invalidates an expired test proof", async () => {
    vi.mocked(testSystemIntegration).mockResolvedValue({
      success: true,
      testId: "proof",
      expiresAt: new Date(Date.now() - 1000).toISOString(),
      steps: [urlStep],
    });
    renderPage();
    await enterUrls();
    expect(
      await screen.findByText(
        "테스트가 만료되었습니다. 전체 연결 테스트를 다시 실행해 주세요.",
      ),
    ).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "등록 신청" })).toBeDisabled();
  });

  it("shows the submit button disabled when menu verification fails, independent of the screen preview", async () => {
    vi.mocked(testSystemIntegration).mockResolvedValue({
      success: false,
      testId: null,
      expiresAt: null,
      steps: [
        urlStep,
        {
          code: "MENU_API",
          status: "FAILED",
          message: "연결 실패",
          responseTimeMs: 1,
          httpStatus: 403,
        },
      ],
    });
    renderPage();
    await enterUrls();
    expect(await screen.findByText("연결 실패")).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "등록 신청" })).toBeDisabled();
  });
});
