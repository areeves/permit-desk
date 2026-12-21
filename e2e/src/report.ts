import { isFailing, type Finding, type Screen } from './accessibility.js';

export interface TestOutcome {
  title: string;
  status: string;
}

export interface ScannedScreen {
  test: string;
  screen: Screen;
}

/** What the automated run cannot tell. Kept next to the report so the two do not drift apart. */
export const notCovered = [
  'What a screen reader says, and in what order.',
  'Keyboard use beyond signing in, the refused-submit focus move and issuing the permit.',
  'Zoom to 200 and 400 percent, text spacing and reflow at 320 pixels wide.',
  'Forced-colors mode and dark mode.',
  'Browsers other than Chromium, and phones and tablets.',
  'Screens off the main path, such as rejections, change requests, withdrawals and venue clashes.',
];

const plural = (count: number, word: string) => `${count} ${word}${count === 1 ? '' : 's'}`;

function describe(screen: Screen, finding: Finding): string {
  return (
    `${screen.name} (${screen.path}): ${finding.help}. Rule ${finding.rule}, ${finding.impact}, ` +
    `${plural(finding.count, 'element')}. First: ${finding.targets.join('; ')}. ` +
    `More: ${finding.helpUrl}`
  );
}

function list(lines: string[], none: string): string[] {
  return lines.length > 0 ? lines.map((line) => `- ${line}`) : [`- ${none}`];
}

/** Rules axe could not decide, with the screens where that happened. */
function needsReview(screens: Screen[]): string[] {
  const byRule = new Map<string, { help: string; screens: string[] }>();
  for (const screen of screens) {
    for (const { rule, help } of screen.needsReview) {
      const entry = byRule.get(rule) ?? { help, screens: [] };
      entry.screens.push(screen.name);
      byRule.set(rule, entry);
    }
  }
  return [...byRule].map(
    ([rule, { help, screens: where }]) => `${help}. Rule ${rule}. On: ${where.join('; ')}.`,
  );
}

/**
 * The run as markdown for the summary page of the CI job. Lists only, no tables, because lists
 * read better with a screen reader.
 */
export function renderSummary(tests: TestOutcome[], scanned: ScannedScreen[]): string {
  const screens = scanned.map((entry) => entry.screen);
  const found = screens.flatMap((screen) =>
    screen.findings.map((finding) => ({ screen, finding })),
  );
  const failing = found.filter(({ finding }) => isFailing(finding));
  const other = found.filter(({ finding }) => !isFailing(finding));
  const passed = tests.filter((test) => test.status === 'passed').length;

  const lines = [
    '## End-to-end and accessibility run',
    '',
    `- Tests: ${passed} of ${tests.length} passed.`,
    `- Screens scanned with axe (WCAG 2.2 AA and best practice): ${screens.length}.`,
    `- Findings that fail the run (serious or critical): ${failing.length}.`,
    `- Other findings (moderate or minor): ${other.length}.`,
    '',
    '### Tests',
    ...list(
      tests.map((test) => `${test.title}: ${test.status}`),
      'No tests ran.',
    ),
    '',
    '### Findings that fail the run',
    ...list(
      failing.map(({ screen, finding }) => describe(screen, finding)),
      'None.',
    ),
    '',
    '### Other findings',
    ...list(
      other.map(({ screen, finding }) => describe(screen, finding)),
      'None.',
    ),
    '',
    '### Axe could not decide, so check by hand',
    ...list(needsReview(screens), 'Nothing.'),
    '',
    '### Screens scanned',
    ...list(
      screens.map(
        (screen) =>
          `${screen.name} (${screen.path}): ` +
          (screen.findings.length === 0
            ? 'no findings.'
            : `${plural(screen.findings.length, 'finding')}.`),
      ),
      'None.',
    ),
    '',
    '### Not covered by this run',
    ...notCovered.map((item) => `- ${item}`),
    '',
  ];
  return lines.join('\n');
}
