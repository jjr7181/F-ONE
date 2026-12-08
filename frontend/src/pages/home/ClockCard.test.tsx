import { describe, expect, it } from "vitest";
import { formatClock } from "@/pages/home/clockUtils";

describe("formatClock", () => {
  it("12시간제와 AM/PM, 초, 날짜·요일을 만든다", () => {
    expect(formatClock(new Date(2026, 11, 7, 14, 5, 9))).toEqual({
      period: "PM",
      time: "02:05:09",
      date: "2026년 12월 7일 월요일",
    });
  });

  it("자정과 정오는 12시로 표시한다", () => {
    expect(formatClock(new Date(2026, 11, 7, 0, 0, 0))).toMatchObject({
      period: "AM",
      time: "12:00:00",
    });
    expect(formatClock(new Date(2026, 11, 7, 12, 30, 0))).toMatchObject({
      period: "PM",
      time: "12:30:00",
    });
  });
});
