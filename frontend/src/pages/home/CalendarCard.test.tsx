import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { CalendarCard } from "@/pages/home/CalendarCard";
import { holidaysOf, monthCells } from "@/pages/home/calendarUtils";

describe("CalendarCard", () => {
  beforeEach(() => {
    vi.useFakeTimers({ toFake: ["Date"] });
    vi.setSystemTime(new Date(2026, 11, 7));
  });
  afterEach(() => vi.useRealTimers());

  it("대체공휴일을 포함한 한국 공휴일을 계산한다", () => {
    const holidays = holidaysOf(2026);
    expect(holidays.get("2026-12-25")).toBeDefined();
    expect(holidays.get("2026-03-02")).toContain("대체공휴일");
  });

  it("월 달력 칸은 일요일 시작이고 7의 배수이다", () => {
    const cells = monthCells(2026, 11); // 2026-12-01은 화요일
    expect(cells.slice(0, 3)).toEqual([null, null, 1]);
    expect(cells.length % 7).toBe(0);
  });

  it("공휴일을 표시하고 날짜를 선택하면 선택 표시가 된다", async () => {
    render(<CalendarCard />);
    expect(screen.getByText("2026년 12월")).toBeInTheDocument();
    const christmas = screen.getByRole("button", { name: /12월 25일/ });
    expect(christmas).toHaveAttribute("title");
    expect(christmas).toHaveAttribute("aria-pressed", "false");
    await userEvent.click(christmas);
    expect(christmas).toHaveAttribute("aria-pressed", "true");
  });

  it("이전·다음 달로 이동한다", async () => {
    render(<CalendarCard />);
    await userEvent.click(screen.getByRole("button", { name: "다음 달" }));
    expect(screen.getByText("2027년 1월")).toBeInTheDocument();
    await userEvent.click(screen.getByRole("button", { name: "이전 달" }));
    await userEvent.click(screen.getByRole("button", { name: "이전 달" }));
    expect(screen.getByText("2026년 11월")).toBeInTheDocument();
  });

  it("오늘 버튼을 누르면 이번 달로 돌아온다", async () => {
    render(<CalendarCard />);
    await userEvent.click(screen.getByRole("button", { name: "다음 달" }));
    await userEvent.click(screen.getByRole("button", { name: "다음 달" }));
    expect(screen.getByText("2027년 2월")).toBeInTheDocument();
    await userEvent.click(screen.getByRole("button", { name: "오늘" }));
    expect(screen.getByText("2026년 12월")).toBeInTheDocument();
  });
});
