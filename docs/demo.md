# Demo video

A script records the happy path as a video: an applicant describes an event, the AI suggests the details, the coordinator routes it, every department approves, and the permit is issued.

## Record it

```sh
docker compose run --rm record-demo
```

- Output: `demo/out/permit-desk-demo.mp4` and `demo/out/permit-desk-demo.vtt`.
- The VTT file holds the on-screen captions with times. It doubles as a transcript for screen-reader users.
- The first run downloads the model, a few gigabytes.
- After changing the recorder, run `docker compose build record-demo`.
- Reusing a database that already holds an issued permit can block the date. The script picks a random Saturday to avoid that. If the permit is still refused, run `docker compose down -v` and record again.

## Waiting for the AI

- Before recording, the script pulls the model and runs an unrecorded practice request, so the recording never includes a model load.
- The real wait is recorded with an on-screen timer, then sped up so it lasts about 4 seconds. Short waits are left alone.
- For a quick, canned run, use `AI_PROVIDER=fake docker compose run --rm record-demo`. The result is instant, so it suits CI, not the final cut.

## Settings

Set these as environment variables.

- `DEMO_WIDTH`, `DEMO_HEIGHT`: video size, default 960 by 540. This is small enough to read on a phone without crowding the layout.
- `DEMO_AI_WAIT_SECONDS`: how long the sped-up wait lasts, default 4.
- `DEMO_PASSWORD`: the demo account password.
- `DEMO_KEEP_RAW`: keep the unprocessed recording.

On failure the script saves `failure.png` and `failure.webm` next to the video.

## Why the app is opened as `permit-desk`

The recorder opens `http://permit-desk`, a network alias of the `web` service. Chromium went to `https://web/` for the name `web` and was refused, whatever the browser flags. If you point `DEMO_BASE_URL` elsewhere, avoid single-word names like that.

## Checks and CI

```sh
cd demo && npm ci && npm run typecheck && npm run format:check && npm test
```

- The `demo` job in CI runs these checks.
- The Demo video workflow records the full stack with the fake AI provider and attaches the video. It runs on request and when `demo/`, `compose.yaml` or the workflow change.
- The Playwright version in `demo/package.json` must match the image tag in `demo/Dockerfile`. Dependabot is told to leave both alone.

## Keeping it current

The sample certificate of insurance in `demo/src/documents.ts` uses placeholder coverage. When the certificate check (AI-2) lands, show it in the video and revisit that value once the required coverage is decided.
