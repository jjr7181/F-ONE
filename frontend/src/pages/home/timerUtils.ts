export const TIMER_PRESET_MINUTES = [5, 10, 25] as const;

export function formatTimer(totalMs: number) {
  const totalSeconds = Math.max(0, Math.ceil(totalMs / 1000));
  const pad = (value: number) => String(value).padStart(2, "0");
  return `${pad(Math.floor(totalSeconds / 60))}:${pad(totalSeconds % 60)}`;
}

// "25"는 25분, "1:30"은 1분 30초로 해석한다. 잘못된 값이거나 0이면 null.
export function parseTimerInput(text: string): number | null {
  const match = /^(\d{1,2})(?::([0-5]?\d))?$/.exec(text.trim());
  if (!match) return null;
  const ms = (Number(match[1]) * 60 + Number(match[2] ?? 0)) * 1000;
  return ms > 0 ? ms : null;
}
