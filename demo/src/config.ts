import { join } from 'node:path';

const env = process.env;

function number(name: string, fallback: number): number {
  const value = Number(env[name]);
  return env[name] && Number.isFinite(value) && value > 0 ? value : fallback;
}

/** Settings, all from environment variables so Compose can pass them through. */
export const config = {
  /** Where the web app is. Inside Compose, the `web` service. */
  baseUrl: env.DEMO_BASE_URL ?? 'http://permit-desk',
  password: env.DEMO_PASSWORD ?? 'permitdesk-demo',

  /**
   * The size of the browser window, and of the video. Small enough that text stays readable
   * when the video is shrunk to a laptop window or a phone held sideways, and large enough that
   * the layout does not collapse.
   */
  width: number('DEMO_WIDTH', 960),
  // Screenshots are stills, so they can be taller than the video and show more of a page.
  height: number('DEMO_HEIGHT', env.DEMO_SCREENSHOTS === '1' ? 720 : 540),
  timeZone: env.DEMO_TIME_ZONE ?? 'America/New_York',

  /** `fake` skips the model: instant, but the suggestions are canned. */
  aiProvider: env.AI_PROVIDER ?? 'ollama',
  ollamaBaseUrl: env.OLLAMA_BASE_URL ?? 'http://ollama:11434',
  ollamaModel: env.OLLAMA_MODEL ?? 'qwen3.5:4b',
  /** The longest the script waits for suggestions before giving up. */
  aiTimeoutMs: number('DEMO_AI_TIMEOUT_SECONDS', 300) * 1000,

  /** The model wait is cut to about this long in the finished video. */
  aiWaitSeconds: number('DEMO_AI_WAIT_SECONDS', 4),

  outDir: env.DEMO_OUT_DIR ?? '/out',
  /** Where the raw recording goes before it is cut and converted. */
  workDir: env.DEMO_WORK_DIR ?? join('/tmp', 'permit-desk-demo'),
  fileName: env.DEMO_FILE_NAME ?? 'permit-desk-demo',
  keepRaw: env.DEMO_KEEP_RAW === '1',

  /** Set to `1` to take the walkthrough's screenshots in place of a video. */
  screenshots: env.DEMO_SCREENSHOTS === '1',
  screenshotDir: env.DEMO_SCREENSHOT_DIR ?? '/screenshots',

  /** A browser to use instead of the one Playwright installed. Only needed outside the image. */
  browserPath: env.DEMO_BROWSER_PATH,
};

export const useModel = config.aiProvider !== 'fake';
