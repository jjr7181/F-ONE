import { useEffect, useState } from "react";
import { Clock } from "lucide-react";
import { formatClock } from "@/pages/home/clockUtils";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";

export function ClockCard() {
  const [now, setNow] = useState(() => new Date());

  useEffect(() => {
    const timer = setInterval(() => setNow(new Date()), 1000);
    return () => clearInterval(timer);
  }, []);

  const { period, time, date } = formatClock(now);

  return (
    <Card>
      <CardHeader className="flex flex-row items-center gap-2 space-y-0">
        <Clock className="size-4 text-muted-foreground" />
        <CardTitle className="text-sm font-medium text-muted-foreground">
          시계
        </CardTitle>
      </CardHeader>
      <CardContent className="flex min-h-0 flex-1 flex-col items-center justify-center gap-1 overflow-y-auto">
        <div className="flex items-baseline gap-2">
          <span className="text-sm font-medium text-muted-foreground">
            {period}
          </span>
          <span className="text-3xl font-semibold tabular-nums">{time}</span>
        </div>
        <p className="text-sm text-muted-foreground">{date}</p>
      </CardContent>
    </Card>
  );
}
