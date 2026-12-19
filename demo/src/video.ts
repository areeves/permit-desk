import { spawn } from 'node:child_process';
import type { Caption, Wait } from './recorder.js';

/** A stretch of the recording that the finished video plays faster. */
export interface Cut {
  fromMs: number;
  toMs: number;
  factor: number;
}

/** Real time kept at the start of a wait, so the viewer sees the click that began it. */
const LEAD_MS = 600;

/** Each wait that is clearly longer than `targetSeconds` is sped up until it lasts that long. */
export function planCuts(waits: Wait[], targetSeconds: number): Cut[] {
  const target = targetSeconds * 1000;
  return waits
    .filter((wait) => wait.toMs - wait.fromMs > LEAD_MS + target + 1500)
    .map((wait) => ({
      fromMs: wait.fromMs + LEAD_MS,
      toMs: wait.toMs,
      factor: (wait.toMs - wait.fromMs - LEAD_MS) / target,
    }));
}

/** Where a moment of the recording lands in the finished video. */
export function outputMs(ms: number, cuts: Cut[]): number {
  let saved = 0;
  for (const cut of cuts) {
    const inside = Math.min(Math.max(ms, cut.fromMs), cut.toMs) - cut.fromMs;
    saved += inside * (1 - 1 / cut.factor);
  }
  return ms - saved;
}

/** ffmpeg filters that play each cut faster and join the pieces. */
export function filterGraph(cuts: Cut[]): string {
  const pieces: string[] = [];
  const add = (from: number, to: number | null, factor: number) => {
    const range = to === null ? `start=${from / 1000}` : `start=${from / 1000}:end=${to / 1000}`;
    pieces.push(`[0:v]trim=${range},setpts=(PTS-STARTPTS)/${factor}[p${pieces.length}]`);
  };
  let cursor = 0;
  for (const cut of cuts) {
    add(cursor, cut.fromMs, 1);
    add(cut.fromMs, cut.toMs, cut.factor);
    cursor = cut.toMs;
  }
  add(cursor, null, 1);
  const joined = pieces.map((_, index) => `[p${index}]`).join('');
  const tail = `concat=n=${pieces.length}:v=1:a=0,fps=25,scale=trunc(iw/2)*2:trunc(ih/2)*2,format=yuv420p[out]`;
  return `${pieces.join(';')};${joined}${tail}`;
}

/** Cuts the raw recording and writes an MP4 that plays in browsers and on phones. */
export function render(input: string, output: string, cuts: Cut[]): Promise<void> {
  const args = [
    ...['-y', '-v', 'error', '-i', input],
    ...['-filter_complex', filterGraph(cuts), '-map', '[out]', '-an'],
    ...['-c:v', 'libx264', '-preset', 'medium', '-crf', '24', '-movflags', '+faststart', output],
  ];
  return new Promise((resolve, reject) => {
    const child = spawn('ffmpeg', args, {
      stdio: ['ignore', 'inherit', 'inherit'],
    });
    child.on('error', (error) => reject(new Error(`Could not run ffmpeg: ${error.message}`)));
    child.on('close', (code) =>
      code === 0 ? resolve() : reject(new Error(`ffmpeg stopped with exit code ${code}.`)),
    );
  });
}

function timestamp(ms: number): string {
  const total = Math.max(0, Math.round(ms));
  const pad = (value: number, width = 2) => String(value).padStart(width, '0');
  const hours = Math.floor(total / 3_600_000);
  const minutes = Math.floor(total / 60_000) % 60;
  const seconds = Math.floor(total / 1000) % 60;
  return `${pad(hours)}:${pad(minutes)}:${pad(seconds)}.${pad(total % 1000, 3)}`;
}

/** The captions as a WebVTT file, timed for the cut video. It doubles as a text transcript. */
export function webvtt(captions: Caption[], cuts: Cut[], totalMs: number): string {
  const lines = ['WEBVTT', ''];
  captions.forEach((caption, index) => {
    const start = outputMs(caption.atMs, cuts);
    const end = outputMs(captions[index + 1]?.atMs ?? totalMs, cuts);
    if (end - start >= 200) {
      lines.push(`${timestamp(start)} --> ${timestamp(end)}`, caption.text, '');
    }
  });
  return lines.join('\n');
}
