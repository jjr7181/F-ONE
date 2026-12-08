import { act, fireEvent, render, screen } from "@testing-library/react";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { TimerCard } from "@/pages/home/TimerCard";
import { formatTimer, parseTimerInput } from "@/pages/home/timerUtils";

describe("formatTimer", () => {
  it("남은 시간을 올림하여 mm:ss로 만든다", () => {
    expect(formatTimer(600_000)).toBe("10:00");
    expect(formatTimer(61_001)).toBe("01:02");
    expect(formatTimer(-5)).toBe("00:00");
  });
});

describe("parseTimerInput", () => {
  it("분 또는 분:초를 밀리초로 바꾸고 잘못된 값은 거절한다", () => {
    expect(parseTimerInput("25")).toBe(1_500_000);
    expect(parseTimerInput("1:30")).toBe(90_000);
    expect(parseTimerInput("0")).toBeNull();
    expect(parseTimerInput("1:75")).toBeNull();
    expect(parseTimerInput("abc")).toBeNull();
  });
});

describe("TimerCard", () => {
  beforeEach(() => vi.useFakeTimers());
  afterEach(() => vi.useRealTimers());

  it("프리셋 선택, 시작, 일시정지, 종료를 처리한다", () => {
    render(<TimerCard />);
    expect(screen.getByRole("timer")).toHaveTextContent("10:00");

    fireEvent.click(screen.getByRole("button", { name: "5분" }));
    expect(screen.getByRole("timer")).toHaveTextContent("05:00");

    fireEvent.click(screen.getByRole("button", { name: "시작" }));
    act(() => {
      vi.advanceTimersByTime(60_000);
    });
    expect(screen.getByRole("timer")).toHaveTextContent("04:00");

    fireEvent.click(screen.getByRole("button", { name: "일시정지" }));
    act(() => {
      vi.advanceTimersByTime(30_000);
    });
    expect(screen.getByRole("timer")).toHaveTextContent("04:00");

    fireEvent.click(screen.getByRole("button", { name: "시작" }));
    act(() => {
      vi.advanceTimersByTime(240_500);
    });
    expect(screen.getByRole("timer")).toHaveTextContent("00:00");
    expect(screen.getByText("시간이 끝났습니다.")).toBeInTheDocument();

    fireEvent.click(screen.getByRole("button", { name: "초기화" }));
    expect(screen.getByRole("timer")).toHaveTextContent("05:00");
  });

  it("숫자를 눌러 시간을 직접 입력한다", () => {
    render(<TimerCard />);
    fireEvent.click(screen.getByRole("timer"));
    const input = screen.getByLabelText("타이머 시간 입력");
    fireEvent.change(input, { target: { value: "2:30" } });
    fireEvent.keyDown(input, { key: "Enter" });
    expect(screen.getByRole("timer")).toHaveTextContent("02:30");

    fireEvent.click(screen.getByRole("timer"));
    fireEvent.change(screen.getByLabelText("타이머 시간 입력"), {
      target: { value: "xx" },
    });
    fireEvent.keyDown(screen.getByLabelText("타이머 시간 입력"), {
      key: "Enter",
    });
    expect(screen.getByRole("timer")).toHaveTextContent("02:30");
  });
});
