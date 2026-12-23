# Demo video

A script records the happy path as a video: an applicant describes an event, the AI suggests the details, the AI checks the insurance certificate, the coordinator routes it, every department approves, and the permit is issued.

## Record it

```sh
docker compose run --rm record-demo
```

- Output: `demo/out/permit-desk-demo.mp4` and `demo/out/permit-desk-demo.vtt`.
- The VTT file holds the on-screen captions with times. It doubles as a transcript for screen-reader users.
- The first run downloads the model, a few gigabytes.
- After changing the recorder, run `docker compose build record-demo`.
- Reusing a database that already holds an issued permit can block the date. The script picks a random Saturday to avoid that. If the permit is still refused, run `docker compose down -v` and record again.

## Walkthrough screenshots

The recorder also takes the screenshots in the [walkthrough](walkthrough.md). They go to `docs/images/`, without the caption bar or the pointer. No video is made in this mode. To refresh them:

```sh
AI_PROVIDER=fake docker compose up --build --detach --wait web
AI_PROVIDER=fake docker compose run --build --rm --no-deps -e DEMO_SCREENSHOTS=1 record-demo
```

Then check that the walkthrough's text and image descriptions still match. The Demo video workflow runs this too, and attaches the images as `walkthrough-screenshots`.

## Waiting for the AI

- Before recording, the script pulls the model and runs an unrecorded practice request, so the recording never includes a model load.
- The real wait is recorded with an on-screen timer, then sped up so it lasts about 4 seconds. Short waits are left alone.
- The certificate check runs in the background after the upload, so it is usually done by the time the video shows it. The video shows it twice: to the applicant before submitting, and to the coordinator before routing. If the check cannot read the certificate, the script stops with the page's message.
- For a quick, canned run, use `AI_PROVIDER=fake docker compose run --rm record-demo`. The result is instant, so it suits CI, not the final cut.

## Settings

Set these as environment variables.

- `DEMO_WIDTH`, `DEMO_HEIGHT`: video size, default 960 by 540. This is small enough to read on a phone without crowding the layout.
- `DEMO_AI_WAIT_SECONDS`: how long the sped-up wait lasts, default 4.
- `DEMO_PASSWORD`: the demo account password.
- `DEMO_KEEP_RAW`: keep the unprocessed recording.

On failure the script saves `failure.png` and `failure.webm` next to the video.

## Why the app is opened as `permit-desk`

The recorder opens `http://permit-desk`, a network alias of the `web` service. Chromium went to `https://web/` for the name `web` and was refused, regardless of the browser flags used. If you point `DEMO_BASE_URL` elsewhere, avoid single-word names like that.

## Checks and CI

```sh
cd demo && npm ci && npm run typecheck && npm run format:check && npm test
```

- The `demo` job in CI runs these checks.
- The Demo video workflow records the full stack with the fake AI provider and attaches the video. It runs on request and when `demo/`, `compose.yaml` or the workflow change.
- The Playwright version in `demo/package.json` must match the image tag in `demo/Dockerfile`, and the version in `e2e/package.json`. Dependabot is told to leave all three alone.

## Keeping it current

Three things must agree, or the video shows warnings it should not:

- The sample certificate in `demo/src/documents.ts` names the organizer in `demo/src/people.ts` and carries the required coverage, $1,000,000. If the rule in [AI assistance](features/ai-assistance.md) changes, change this value too.
- The fake provider's canned certificate (`FakeCertificateExtractor` in the API) insures the same organizer and covers any date. A test checks that it raises no flags for that organizer. Without it, a fake run would show a "different organizer" warning.
- The captions in `demo/src/steps/` say that flags are warnings. Revisit them if the check ever starts to block anything.

When another feature changes what the happy path shows, add its step to `demo/src/story.ts` in the same pull request.

The [end-to-end tests](architecture/testing-and-ci.md#end-to-end-and-accessibility) reuse the sign-in and applicant steps in `demo/src`, and the sample people, event and documents. A renamed label or button breaks both the video and those tests, so fix them together.

## Ideas not built yet

Opt-in audio narration from an offline text-to-speech engine, which could also serve as audio description, and captions as a subtitle track.
