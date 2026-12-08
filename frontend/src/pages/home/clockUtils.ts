const DAYS = ["일", "월", "화", "수", "목", "금", "토"];

export function formatClock(now: Date) {
  const hours = now.getHours();
  const pad = (value: number) => String(value).padStart(2, "0");
  return {
    period: hours < 12 ? "AM" : "PM",
    time: `${pad(hours % 12 === 0 ? 12 : hours % 12)}:${pad(now.getMinutes())}:${pad(now.getSeconds())}`,
    date: `${now.getFullYear()}년 ${now.getMonth() + 1}월 ${now.getDate()}일 ${DAYS[now.getDay()]}요일`,
  };
}
