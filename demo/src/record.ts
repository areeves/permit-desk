import { copyFile, mkdir, rm, stat, chown, writeFile } from 'node:fs/promises';
import { join } from 'node:path';
import type { BrowserContext, Page } from 'playwright';
import { launch, openContext } from './browser.js';
import { config, useModel } from './config.js';
import { planEvent } from './event.js';
import { pullModel, rehearse } from './model.js';
import { waitForWeb } from './preflight.js';
import { Recorder } from './recorder.js';
import { tellStory } from './story.js';
import { planCuts, render, webvtt } from './video.js';

const seconds = (ms: number) => `${Math.round(ms / 1000)} s`;

/** Gives the files to whoever owns the output folder, so they are not stuck as root's. */
async function handOver(files: string[]): Promise<void> {
  try {
    const { uid, gid } = await stat(config.outDir);
    await Promise.all(files.map((file) => chown(file, uid, gid)));
  } catch {
    // Not every platform allows it, and the files are fine either way.
  }
}

async function main(): Promise<void> {
  await mkdir(config.outDir, { recursive: true });
  await rm(config.workDir, { recursive: true, force: true });
  await mkdir(config.workDir, { recursive: true });
  if (config.screenshots) {
    await mkdir(config.screenshotDir, { recursive: true });
  }

  const plan = planEvent();
  console.log(`Recording at ${config.width}x${config.height}. Event date: ${plan.date}.`);
  await waitForWeb();
  const browser = await launch();
  let context: BrowserContext | undefined;
  let page: Page | undefined;
  let rec: Recorder | undefined;
  let failure: unknown;

  try {
    if (useModel) {
      await pullModel();
      await rehearse(browser, plan);
    } else {
      console.log('AI_PROVIDER is fake: the suggestions are canned and come back at once.');
    }
    context = await openContext(browser, config.screenshots ? undefined : config.workDir);
    page = await context.newPage();
    rec = new Recorder(page, config.screenshots ? { pace: 0, shotDir: config.screenshotDir } : {});
    await tellStory(rec, browser, plan);
  } catch (error) {
    failure = error;
    await page?.screenshot({ path: join(config.outDir, 'failure.png') }).catch(() => undefined);
  }

  // Closing the window is what finishes the video file.
  const raw = await page?.video()?.path();
  await context?.close();
  await browser.close();

  if (config.screenshots && rec && !failure) {
    await handOver(rec.shots);
    console.log(`Wrote ${rec.shots.join(', ')}`);
    return;
  }

  if (failure || !rec || !raw) {
    if (raw) {
      await copyFile(raw, join(config.outDir, 'failure.webm')).catch(() => undefined);
    }
    await handOver([join(config.outDir, 'failure.png'), join(config.outDir, 'failure.webm')]);
    throw failure ?? new Error('Nothing was recorded.');
  }

  const total = rec.elapsed();
  const cuts = planCuts(rec.waits, config.aiWaitSeconds);
  const video = join(config.outDir, `${config.fileName}.mp4`);
  const captions = join(config.outDir, `${config.fileName}.vtt`);
  await render(raw, video, cuts);
  await writeFile(captions, webvtt(rec.captions, cuts, total));
  const written = [video, captions];
  if (config.keepRaw) {
    const kept = join(config.outDir, `${config.fileName}.webm`);
    await copyFile(raw, kept);
    written.push(kept);
  }
  await handOver(written);

  const waited = rec.waits.reduce((sum, wait) => sum + wait.toMs - wait.fromMs, 0);
  console.log(`Recorded ${seconds(total)}, of which ${seconds(waited)} was waiting for the model.`);
  console.log(
    cuts.length > 0 ? 'The wait was sped up in the video.' : 'No wait was long enough to speed up.',
  );
  console.log(`Wrote ${written.join(' and ')}`);
}

main().catch((error: unknown) => {
  console.error(error instanceof Error ? error.message : error);
  process.exitCode = 1;
});
