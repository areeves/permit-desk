import { join } from 'node:path';
import type { Locator, Page } from 'playwright';

export interface Caption {
  atMs: number;
  text: string;
}

export interface Wait {
  fromMs: number;
  toMs: number;
}

export interface Options {
  /** 1 for a recording that a person follows, 0 for a run that should be quick. */
  pace?: number;
  /** A folder to save screenshots in. Without one, `shot` does nothing. */
  shotDir?: string;
}

export const pause = (ms: number) => new Promise<void>((resolve) => setTimeout(resolve, ms));

/**
 * Drives a page the way a person would, slowly enough to follow, and keeps a log of the captions
 * and the slow waits. The log is how the video is cut and captioned afterwards.
 */
export class Recorder {
  readonly captions: Caption[] = [];
  readonly waits: Wait[] = [];
  private readonly startedAt = Date.now();
  private waitStart: number | null = null;
  private readonly pace: number;
  private readonly shotDir: string | undefined;
  /** The screenshot files written so far. */
  readonly shots: string[] = [];

  constructor(
    readonly page: Page,
    options: Options = {},
  ) {
    this.pace = options.pace ?? 1;
    this.shotDir = options.shotDir;
  }

  /** Milliseconds since the recording began. */
  elapsed(): number {
    return Date.now() - this.startedAt;
  }

  /** Shows a caption on the page, and keeps it for the caption file. */
  async say(text: string): Promise<void> {
    this.captions.push({ atMs: this.elapsed(), text });
    await this.page.evaluate((caption) => window.__demo.caption(caption), text);
  }

  /**
   * Saves what the window shows with `focus` in the middle, without the caption bar and the
   * pointer. Only the first shot of a name is kept, so a repeated step gives one picture.
   */
  async shot(name: string, focus: Locator): Promise<void> {
    if (!this.shotDir) {
      return;
    }
    const file = join(this.shotDir, `${name}.png`);
    if (this.shots.includes(file)) {
      return;
    }
    await focus.evaluate((element) => element.scrollIntoView({ block: 'center' }));
    await this.page.mouse.move(0, 0);
    await this.page.evaluate(() => window.__demo.setClean(true));
    await this.page.screenshot({ path: file, animations: 'disabled' });
    await this.page.evaluate(() => window.__demo.setClean(false));
    this.shots.push(file);
  }

  /** Lets the viewer read what is on the screen. */
  async hold(ms: number): Promise<void> {
    await pause(ms * this.pace);
  }

  /** Starts a wait that the finished video may speed up, with a timer on screen. */
  async beginWait(label: string): Promise<void> {
    this.waitStart = this.elapsed();
    await this.page.evaluate((text) => window.__demo.startTimer(text), label);
  }

  async endWait(): Promise<void> {
    if (this.waitStart !== null) {
      this.waits.push({ fromMs: this.waitStart, toMs: this.elapsed() });
      this.waitStart = null;
    }
    await this.page.evaluate(() => window.__demo.stopTimer());
  }

  /** Scrolls smoothly until the element is in the middle of the window. */
  async reveal(target: Locator): Promise<void> {
    if (this.pace === 0) {
      return;
    }
    await target.evaluate((element) =>
      element.scrollIntoView({ behavior: 'smooth', block: 'center' }),
    );
    // Done when the scroll position has stopped changing between two checks.
    await this.page.waitForFunction(
      '(() => { const y = window.scrollY; const same = window.__demoY === y; window.__demoY = y; return same; })()',
      undefined,
      { polling: 100 },
    );
  }

  /** Moves the pointer to the element and gives it time to arrive, so the viewer sees where. */
  async point(target: Locator, options: { quick?: boolean } = {}): Promise<void> {
    await this.reveal(target);
    await target.hover();
    await pause(350 * (options.quick ? 0.4 : 1) * this.pace);
  }

  async click(target: Locator, options: { quick?: boolean } = {}): Promise<void> {
    await this.point(target, options);
    await target.click();
    await pause(250 * (options.quick ? 0.4 : 1) * this.pace);
  }

  /** Clicks the field and types into it one key at a time. */
  async type(target: Locator, text: string, delay = 22): Promise<void> {
    if (this.pace === 0) {
      await target.fill(text);
      return;
    }
    await this.click(target, { quick: true });
    await target.pressSequentially(text, { delay });
    await pause(200);
  }

  /** Fills a field in one go, for values that would only slow the video down when typed. */
  async fill(target: Locator, text: string): Promise<void> {
    await this.reveal(target);
    await target.hover();
    await pause(200 * this.pace);
    await target.fill(text);
    await pause(150 * this.pace);
  }
}
