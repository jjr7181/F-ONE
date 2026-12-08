import { beforeEach, describe, expect, it, vi } from "vitest";
import { render, screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { MyRequestsPage } from "./MyRequestsPage";
import { getMyMenuRequests } from "@/api/requests";
import {
  cancelSystemIntegrationApplication,
  getMySystemIntegrationApplications,
} from "@/api/system-applications";

vi.mock("@/api/requests", () => ({
  getMyMenuRequests: vi.fn(),
  cancelMenuRequest: vi.fn(),
}));
vi.mock("@/api/system-applications", () => ({
  getMySystemIntegrationApplications: vi.fn(),
  cancelSystemIntegrationApplication: vi.fn(),
}));

function renderPage() {
  const client = new QueryClient({
    defaultOptions: { queries: { retry: false }, mutations: { retry: false } },
  });
  return render(
    <QueryClientProvider client={client}>
      <MyRequestsPage />
    </QueryClientProvider>,
  );
}

beforeEach(() => {
  vi.resetAllMocks();
  vi.mocked(getMyMenuRequests).mockResolvedValue({
    content: [],
    page: 0,
    size: 20,
    totalElements: 0,
    totalPages: 0,
  });
  vi.mocked(getMySystemIntegrationApplications).mockResolvedValue({
    content: [],
    page: 0,
    size: 20,
    totalElements: 0,
    totalPages: 0,
  });
});

describe("MyRequestsPage", () => {
  it("renders menu requests in the 메뉴 신청 tab by default", async () => {
    vi.mocked(getMyMenuRequests).mockResolvedValue({
      content: [
        {
          requestId: "req-1",
          userId: "user-1",
          systemId: "SYS_A",
          menuCode: "MENU_A",
          status: "PENDING",
          requestMessage: "업무상 필요",
          decisionReason: null,
          requestedAt: new Date().toISOString(),
          processedAt: null,
          processedBy: null,
        },
      ],
      page: 0,
      size: 20,
      totalElements: 1,
      totalPages: 1,
    });

    renderPage();

    expect(await screen.findByText("SYS_A")).toBeInTheDocument();
    expect(getMySystemIntegrationApplications).not.toHaveBeenCalled();
  });

  it("shows integration applications in the 등록 신청 tab and cancels a pending one", async () => {
    vi.mocked(getMySystemIntegrationApplications).mockResolvedValue({
      content: [
        {
          applicationId: "app-1",
          applicantUserId: "user-1",
          applicantLoginId: "user1",
          systemId: "NEW_SYS",
          systemName: "New System",
          description: null,
          baseUrl: "https://example.com",
          embeddedBaseUrl: "https://example.com/embed",
          menuApiPath: "/api/menus",
          ssoRequired: true,
          status: "PENDING",
          submittedAt: new Date().toISOString(),
          decidedAt: null,
          decidedBy: null,
          decisionReason: null,
          menuSyncStatus: "NOT_STARTED",
          menuSyncRunId: null,
          menuSyncError: null,
          requestMessage: "연동 필요",
        },
      ],
      page: 0,
      size: 20,
      totalElements: 1,
      totalPages: 1,
    });
    vi.mocked(cancelSystemIntegrationApplication).mockResolvedValue({
      applicationId: "app-1",
      applicantUserId: "user-1",
      applicantLoginId: "user1",
      systemId: "NEW_SYS",
      systemName: "New System",
      description: null,
      baseUrl: "https://example.com",
      embeddedBaseUrl: "https://example.com/embed",
      menuApiPath: "/api/menus",
      ssoRequired: true,
      status: "CANCELLED",
      submittedAt: new Date().toISOString(),
      decidedAt: null,
      decidedBy: null,
      decisionReason: null,
      menuSyncStatus: "NOT_STARTED",
      menuSyncRunId: null,
      menuSyncError: null,
      requestMessage: "연동 필요",
    });

    renderPage();

    await userEvent.click(screen.getByRole("tab", { name: "등록 신청" }));
    expect(await screen.findByText("New System")).toBeInTheDocument();
    expect(screen.queryByText("메뉴 sync")).not.toBeInTheDocument();

    await userEvent.click(screen.getByRole("button", { name: "취소" }));
    const dialog = await screen.findByRole("alertdialog");
    await userEvent.click(
      within(dialog).getByRole("button", { name: "취소하기" }),
    );

    expect(cancelSystemIntegrationApplication).toHaveBeenCalledWith(
      "app-1",
      expect.anything(),
    );
  });
});
