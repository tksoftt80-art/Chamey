export type CaptionCue = {
  startMs: number;
  endMs: number;
  body: string;
};

function parseTimestamp(value: string): number {
  const normalized = value.trim().replace(",", ".");
  const parts = normalized.split(":");
  if (parts.length === 3) {
    const hours = Number(parts[0]);
    const minutes = Number(parts[1]);
    const seconds = Number(parts[2]);
    return Math.round(((hours * 60 + minutes) * 60 + seconds) * 1000);
  }
  if (parts.length === 2) {
    const minutes = Number(parts[0]);
    const seconds = Number(parts[1]);
    return Math.round((minutes * 60 + seconds) * 1000);
  }
  return Math.round(Number(normalized) * 1000);
}

export function parseVtt(vtt: string): CaptionCue[] {
  const cues: CaptionCue[] = [];
  const blocks = vtt.replace(/^\uFEFF/, "").split(/\n\s*\n/);
  for (const block of blocks) {
    const lines = block.split(/\r?\n/).map((line) => line.trim()).filter(Boolean);
    const timing = lines.find((line) => line.includes("-->"));
    if (!timing) {
      continue;
    }
    const [startRaw, endRaw] = timing.split("-->").map((part) => part.trim().split(" ")[0] ?? "");
    const body = lines.filter((line) => line !== timing && !/^\d+$/.test(line) && line !== "WEBVTT").join(" ").trim();
    if (!body) {
      continue;
    }
    const startMs = parseTimestamp(startRaw ?? "0");
    const endMs = parseTimestamp(endRaw ?? "0");
    if (endMs > startMs) {
      cues.push({ startMs, endMs, body });
    }
  }
  return cues;
}

function formatTimestamp(ms: number): string {
  const total = Math.max(0, ms);
  const hours = Math.floor(total / 3_600_000);
  const minutes = Math.floor((total % 3_600_000) / 60_000);
  const seconds = Math.floor((total % 60_000) / 1000);
  const millis = total % 1000;
  return `${String(hours).padStart(2, "0")}:${String(minutes).padStart(2, "0")}:${String(seconds).padStart(2, "0")}.${String(millis).padStart(3, "0")}`;
}

export function serializeVtt(cues: CaptionCue[]): string {
  const body = cues
    .map((cue, index) => `${index + 1}\n${formatTimestamp(cue.startMs)} --> ${formatTimestamp(cue.endMs)}\n${cue.body}`)
    .join("\n\n");
  return `WEBVTT\n\n${body}\n`;
}
