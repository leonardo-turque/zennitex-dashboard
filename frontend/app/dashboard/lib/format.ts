export function formatCompactNumber(value: number): string {
  return new Intl.NumberFormat("pt-BR", {
    notation: value >= 10000 ? "compact" : "standard",
    maximumFractionDigits: value >= 10000 ? 1 : 0,
  }).format(value);
}

/** "2026-06-18" | ISO → "18 Jun" */
export function formatChartDate(value: string): string {
  const parsed = parseFlexibleDate(value);
  if (!parsed) {
    return value;
  }

  return new Intl.DateTimeFormat("pt-BR", {
    day: "2-digit",
    month: "short",
  })
    .format(parsed)
    .replace(".", "")
    .replace(" de ", " ");
}

/** "14" | "14:00" | ISO hour → "14:00" */
export function formatChartHour(value: string): string {
  if (/^\d{1,2}:\d{2}$/.test(value)) {
    return value;
  }

  if (/^\d{1,2}$/.test(value)) {
    return `${value.padStart(2, "0")}:00`;
  }

  const parsed = parseFlexibleDate(value);
  if (!parsed) {
    return value;
  }

  return new Intl.DateTimeFormat("pt-BR", {
    hour: "2-digit",
    minute: "2-digit",
    hour12: false,
  }).format(parsed);
}

function parseFlexibleDate(value: string): Date | null {
  const dateOnly = /^(\d{4})-(\d{2})-(\d{2})$/.exec(value);
  if (dateOnly) {
    const year = Number(dateOnly[1]);
    const month = Number(dateOnly[2]) - 1;
    const day = Number(dateOnly[3]);
    return new Date(year, month, day);
  }

  const asDate = new Date(value);
  if (Number.isNaN(asDate.getTime())) {
    return null;
  }

  return asDate;
}
