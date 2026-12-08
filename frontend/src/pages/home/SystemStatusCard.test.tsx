import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { beforeEach, describe, expect, it, vi } from "vitest";
import { useMySystems } from "@/hooks/useMySystems";
import { SystemStatusCard } from "@/pages/home/SystemStatusCard";
import { checkReachable } from "@/pages/home/systemStatus";

vi.mock("@/hooks/useMySystems", () => ({ useMySystems: vi.fn() }));
vi.mock("@/pages/home/systemStatus", () => ({ checkReachable: vi.fn() }));

const system = (systemId: string, baseUrl: string) => ({
  systemId,
  systemName: `시스템 ${systemId}`,
  baseUrl,
  embeddedBaseUrl: "",
  ssoRequired: false,
});

function renderCard() {
  const client = new QueryClient();
  return render(
    <QueryClientProvider client={client}>
      <SystemStatusCard />
    </QueryClientProvider>,
  );
}

describe("SystemStatusCard", () => {
  beforeEach(() => vi.resetAllMocks());

  it("시스템별 접속 가능 여부를 표시한다", async () => {
    vi.mocked(useMySystems).mockReturnValue({
      data: [system("A", "http://a.local"), system("B", "http://b.local")],
      isLoading: false,
    } as never);
    vi.mocked(checkReachable).mockImplementation(async (url) =>
      url.includes("a.local"),
    );

    renderCard();

    await waitFor(() => {
      expect(screen.getByText("접속 가능")).toBeInTheDocument();
      expect(screen.getByText("접속 불가")).toBeInTheDocument();
    });
  });

  it("주소가 없는 시스템은 확인하지 않고, 대상이 없으면 안내한다", () => {
    vi.mocked(useMySystems).mockReturnValue({
      data: [system("A", "")],
      isLoading: false,
    } as never);

    renderCard();

    expect(screen.getByText("연결된 시스템이 없습니다.")).toBeInTheDocument();
    expect(checkReachable).not.toHaveBeenCalled();
  });

  it("검사 중 버튼을 누르면 안내를 표시하고 중복 검사는 하지 않는다", async () => {
    vi.mocked(useMySystems).mockReturnValue({
      data: [system("A", "http://a.local")],
      isLoading: false,
    } as never);
    let finishCheck!: (reachable: boolean) => void;
    vi.mocked(checkReachable).mockImplementation(
      () =>
        new Promise((resolve) => {
          finishCheck = resolve;
        }),
    );

    renderCard();
    await waitFor(() => expect(checkReachable).toHaveBeenCalledTimes(1));

    const refreshButton = screen.getByRole("button", { name: "상태 새로고침" });
    expect(refreshButton).toBeEnabled();
    fireEvent.click(refreshButton);

    expect(
      screen.getByText("상태를 확인하고 있습니다. 잠시만 기다려 주세요."),
    ).toBeInTheDocument();
    expect(checkReachable).toHaveBeenCalledTimes(1);

    finishCheck(true);
    await waitFor(() =>
      expect(
        screen.queryByText("상태를 확인하고 있습니다. 잠시만 기다려 주세요."),
      ).not.toBeInTheDocument(),
    );
  });

  it("검사가 즉시 끝나도 수동 새로고침 시 잠시 회전하고 다시 검사한다", async () => {
    vi.mocked(useMySystems).mockReturnValue({
      data: [system("A", "http://a.local")],
      isLoading: false,
    } as never);
    vi.mocked(checkReachable).mockResolvedValue(true);

    renderCard();
    await screen.findByText("접속 가능");
    const refreshButton = screen.getByRole("button", { name: "상태 새로고침" });
    await waitFor(() =>
      expect(refreshButton.querySelector("svg")).not.toHaveClass("animate-spin"),
    );

    fireEvent.click(refreshButton);

    await waitFor(() => expect(checkReachable).toHaveBeenCalledTimes(2));
    expect(refreshButton.querySelector("svg")).toHaveClass("animate-spin");
    await waitFor(
      () =>
        expect(refreshButton.querySelector("svg")).not.toHaveClass(
          "animate-spin",
        ),
      { timeout: 2000 },
    );
  });
});
