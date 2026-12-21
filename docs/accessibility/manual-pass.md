# Manual accessibility pass

A person works through the main screens with a screen reader and the keyboard. The automated run cannot tell what a screen reader says, or whether the order and the focus moves make sense. This checklist covers that gap. The automated tests stay as the guard against regressions.

Findings go in [findings.md](findings.md). The target is [WCAG 2.2 AA](../architecture/overview.md#quality-targets).

## Setup

- Screen reader and browser: NVDA with Chrome, on Windows. Other pairs are not covered yet.
- Start the app with the fake AI provider: `AI_PROVIDER=fake docker compose up --build --detach --wait web`.
- Sign in with the demo accounts in [sign-in and roles](../features/sign-in.md#demo-accounts).
- Open NVDA's speech viewer (NVDA menu, Tools, Speech viewer) so the spoken text can be copied into a finding.
- Start from the list of rules axe could not decide. It is at the end of the `summary.md` of the latest [end-to-end run](../architecture/testing-and-ci.md#end-to-end-and-accessibility), under "Axe could not decide, so check by hand". Check each rule on the screens named there.

## Useful NVDA keys

- Headings: `H`, or `1` to `6` for a level.
- Landmarks: `D`. Forms: `F`. Tables: `T`. Buttons: `B`. Links: `K`.
- Table cells: `Ctrl+Alt` with the arrow keys.
- List of headings, links, landmarks and form fields: `NVDA+F7`.
- Read everything from here: `NVDA+Down arrow`. Stop speech: `Ctrl`.
- Switch between browse mode and focus mode: `NVDA+Space`.

## Checks for every screen

Record a finding for each answer of no.

- The page title and the first heading say where I am.
- Headings and landmarks give a sensible outline. Each section has a name.
- The reading order matches the visual order.
- Every control has a name that makes sense out of context, and says its role and state.
- Tab order follows the reading order, and nothing is skipped or trapped.
- The focus mark is always visible and is not hidden behind other content.
- Every control works by keyboard alone, and each click target is at least 24 by 24 pixels.
- When a view changes after an action, focus goes somewhere sensible, and the change is announced once.
- Status messages and errors are announced without moving focus away from the work, unless focus is meant to move.
- Loading indicators are announced, and the loaded content is announced or easy to find.
- Links and buttons are not mixed up: links go places, buttons do things.
- Dates, times and statuses read clearly, not as raw codes.

## Screens and flows

### Sign-in

- Reaching the form, and the order of the fields and the button.
- A refused sign-in: the alert is announced, and focus stays usable.
- Pasting into the password field works, so a password manager can be used.
- Signing out: where focus lands.

### Applicant

- The list of applications: the table name, column headers and row headers read correctly, and each event name is a link.
- New application: each field has a label, a hint where needed, and its required state.
- Refused submit: the list of problems takes focus, each item links to its control, and the control's own error is read with it.
- Describe the event, and the suggestions that follow: the status is announced, and "Use this", "Keep mine" and "Looks right" say which field they apply to.
- Attachments: each upload control says which document it is for, and an upload error is read with it.
- Certificate check: the pending, finished and failed states are announced.
- Submit, and the confirmation that follows.
- Withdraw: the dialog takes focus, names itself, traps focus while open, closes with Escape, and returns focus to the button that opened it.
- A change request from a reviewer: where it appears, and how its comment is read.
- The application's history list.

### Coordinator

- The routing queue and the permit queue: table names and headers.
- The application page: facts, certificate check, suggested departments, clashes and history each have a name and read in a sensible order.
- Venue clash warnings are read, and a person can tell a warning from a block.
- Sending to review: the result is announced.
- Issuing the permit: afterwards focus lands on the "Permit" heading, and the success message is read.
- Issuing when an issued permit already holds the venue: the error is read, and the disabled button is understandable.

### Reviewer

- The review queue: table name and headers.
- The application page and its documents.
- The decision form: approve, request changes and reject.
- Request changes or reject with no comment: focus moves to the comment field, and its error is read with it.
- Reject: the dialog behaves as described for withdraw above.
- After a decision: the result is announced, and focus is not lost.

## Beyond the screen reader

Do these once per screen, with NVDA off.

- Zoom the browser to 200 percent, then 400 percent. Nothing is cut off, and there is no sideways scrolling except in tables.
- Make the window 320 pixels wide. The page reflows.
- Apply the text spacing bookmarklet from the WCAG test guidance. No text is lost or overlaps.
- Turn on a Windows contrast theme. Text, borders, focus marks and states stay visible.
- Turn on dark mode in the system settings, and check contrast.

## Not covered

- Other screen readers and browsers, and phones and tablets.
- Screens that need a database state that the demo data does not give.
- Whether the AI suggestions are good. That is the job of the [evaluation](../architecture/testing-and-ci.md#ai-evaluation).

## When it is done

- Put each finding in [findings.md](findings.md) in the same pull request that records the pass, or in a pull request of its own.
- Write the date, the NVDA and Chrome versions, and the commit tested at the top of the findings file.
- Fix each finding in its own small pull request. The fix adds an automated check when axe or Playwright can catch the problem, and moves the finding to "Fixed".
- Repeat the pass before a release, or when a screen changes a lot.
