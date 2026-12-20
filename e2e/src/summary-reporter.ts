import { mkdir, writeFile } from 'node:fs/promises';
import { join } from 'node:path';
import type { Reporter, TestCase, TestResult } from '@playwright/test/reporter';
import type { Screen } from './accessibility.js';
import { outDir, scansAttachment } from './out.js';
import { renderSummary, type ScannedScreen, type TestOutcome } from './report.js';

/** Writes `summary.md` in the output folder: the run as lists, for the CI summary page. */
export default class SummaryReporter implements Reporter {
  private readonly tests: TestOutcome[] = [];
  private readonly scanned: ScannedScreen[] = [];

  onTestEnd(test: TestCase, result: TestResult): void {
    this.tests.push({ title: test.title, status: result.status });
    for (const attachment of result.attachments) {
      if (attachment.name === scansAttachment && attachment.body) {
        const screens = JSON.parse(attachment.body.toString()) as Screen[];
        this.scanned.push(...screens.map((screen) => ({ test: test.title, screen })));
      }
    }
  }

  async onEnd(): Promise<void> {
    await mkdir(outDir, { recursive: true });
    await writeFile(join(outDir, 'summary.md'), renderSummary(this.tests, this.scanned));
  }
}
