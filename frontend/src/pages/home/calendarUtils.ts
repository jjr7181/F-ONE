import Holidays from "date-holidays";

const holidayRules = new Holidays("KR");

export const key = (year: number, month: number, day: number) =>
  `${year}-${String(month + 1).padStart(2, "0")}-${String(day).padStart(2, "0")}`;

// 해당 연도의 공휴일(대체공휴일 포함)을 "YYYY-MM-DD" → 이름으로 돌려준다.
export function holidaysOf(year: number) {
  const result = new Map<string, string>();
  for (const holiday of holidayRules.getHolidays(year)) {
    if (holiday.type === "public") {
      result.set(holiday.date.slice(0, 10), holiday.name);
    }
  }
  return result;
}

// 일요일부터 시작하는 달력 칸. 앞뒤 빈칸은 null.
export function monthCells(year: number, month: number) {
  const first = new Date(year, month, 1).getDay();
  const length = new Date(year, month + 1, 0).getDate();
  const cells: (number | null)[] = [
    ...Array.from({ length: first }, () => null),
    ...Array.from({ length }, (_, index) => index + 1),
  ];
  while (cells.length % 7 !== 0) cells.push(null);
  return cells;
}
