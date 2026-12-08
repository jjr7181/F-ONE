interface ComingSoonProps {
  title: string;
}

export function ComingSoonPage({ title }: ComingSoonProps) {
  return (
    <div className="flex flex-col items-start gap-2">
      <h1 className="text-xl font-semibold">{title}</h1>
      <p className="text-sm text-muted-foreground">
        다음 단계에서 구현될 화면입니다.
      </p>
    </div>
  );
}
