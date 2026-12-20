import AxeBuilder from '@axe-core/playwright';
import type { Page } from '@playwright/test';

/** WCAG 2.0 to 2.2 at levels A and AA, plus axe's own best-practice rules. */
export const axeTags = ['wcag2a', 'wcag2aa', 'wcag21a', 'wcag21aa', 'wcag22aa', 'best-practice'];

export type Impact = 'minor' | 'moderate' | 'serious' | 'critical';

/** Findings with these impacts fail the run. The others are listed in the summary. */
export const failingImpacts: readonly Impact[] = ['serious', 'critical'];

const maxTargets = 3;

export interface Finding {
  rule: string;
  impact: Impact;
  help: string;
  helpUrl: string;
  /** How many elements break the rule. */
  count: number;
  /** Selectors of the first few of them. */
  targets: string[];
}

export interface Screen {
  name: string;
  /** The path of the page, without the host. */
  path: string;
  findings: Finding[];
  /** Rules axe could not decide on its own. A person has to look. */
  needsReview: { rule: string; help: string }[];
}

type Violation = Awaited<ReturnType<AxeBuilder['analyze']>>['violations'][number];

function toFinding(violation: Violation): Finding {
  return {
    rule: violation.id,
    impact: violation.impact ?? 'minor',
    help: violation.help,
    helpUrl: violation.helpUrl,
    count: violation.nodes.length,
    targets: violation.nodes
      .slice(0, maxTargets)
      .map((node) => node.target.map((part) => String(part)).join(' ')),
  };
}

/** Scans the page as it is now. */
export async function scanPage(page: Page, name: string): Promise<Screen> {
  const results = await new AxeBuilder({ page }).withTags(axeTags).analyze();
  return {
    name,
    path: new URL(page.url()).pathname,
    findings: results.violations.map(toFinding),
    needsReview: results.incomplete.map(({ id, help }) => ({ rule: id, help })),
  };
}

export const isFailing = (finding: Finding): boolean => failingImpacts.includes(finding.impact);

/** One line for each finding that fails the run, naming the screen, for the test's failure message. */
export function failures(screens: Screen[]): string[] {
  return screens.flatMap((screen) =>
    screen.findings
      .filter(isFailing)
      .map(
        (finding) =>
          `${screen.name}: ${finding.help} (${finding.rule}, ${finding.impact}, ` +
          `${finding.count} element${finding.count === 1 ? '' : 's'}, first: ${finding.targets[0]})`,
      ),
  );
}
