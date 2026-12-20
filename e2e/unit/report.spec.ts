import { expect, test } from '@playwright/test';
import { failures, type Finding, type Screen } from '../src/accessibility.js';
import { notCovered, renderSummary } from '../src/report.js';

const finding = (impact: Finding['impact'], rule = 'color-contrast'): Finding => ({
  rule,
  impact,
  help: 'Elements must meet minimum color contrast ratio thresholds',
  helpUrl: `https://dequeuniversity.com/rules/axe/4.14/${rule}`,
  count: 2,
  targets: ['.MuiButton-root', '#input-eventName'],
});

const screen = (name: string, findings: Finding[], rules: string[] = []): Screen => ({
  name,
  path: '/applications/7',
  findings,
  needsReview: rules.map((rule) => ({ rule, help: `Help for ${rule}` })),
});

test.describe('failures', () => {
  test('only serious and critical findings fail the run', () => {
    const screens = [
      screen('Editor', [finding('minor'), finding('moderate'), finding('serious')]),
      screen('Queue', [finding('critical', 'label')]),
    ];

    const lines = failures(screens);

    expect(lines).toHaveLength(2);
    expect(lines[0]).toContain('Editor');
    expect(lines[0]).toContain('serious');
    expect(lines[1]).toContain('Queue');
    expect(lines[1]).toContain('critical');
  });

  test('a clean scan gives nothing', () => {
    expect(failures([screen('Queue', [])])).toEqual([]);
  });
});

test.describe('summary', () => {
  const tests = [
    { title: 'first', status: 'passed' },
    { title: 'second', status: 'failed' },
  ];

  test('counts the tests, screens and findings, and uses lists only', () => {
    const text = renderSummary(tests, [
      { test: 'first', screen: screen('Editor', [finding('serious'), finding('minor')]) },
      { test: 'first', screen: screen('Queue', []) },
    ]);

    expect(text).toContain('- Tests: 1 of 2 passed.');
    expect(text).toContain('- Screens scanned with axe (WCAG 2.2 AA and best practice): 2.');
    expect(text).toContain('- Findings that fail the run (serious or critical): 1.');
    expect(text).toContain('- Other findings (moderate or minor): 1.');
    expect(text).toContain('- Queue (/applications/7): no findings.');
    expect(text).not.toMatch(/^\|/m);
  });

  test('says when there is nothing to report', () => {
    const text = renderSummary(
      [{ title: 'only', status: 'passed' }],
      [{ test: 'only', screen: screen('Queue', []) }],
    );

    expect(text).toMatch(/### Findings that fail the run\n- None\./);
    expect(text).toMatch(/### Other findings\n- None\./);
    expect(text).toMatch(/### Axe could not decide, so check by hand\n- Nothing\./);
  });

  test('groups what axe could not decide by rule', () => {
    const text = renderSummary(tests, [
      { test: 'first', screen: screen('Editor', [], ['color-contrast']) },
      { test: 'first', screen: screen('Queue', [], ['color-contrast']) },
    ]);

    expect(text).toContain('Help for color-contrast. Rule color-contrast. On: Editor; Queue.');
  });

  test('always lists what the run does not cover', () => {
    const text = renderSummary([], []);

    for (const item of notCovered) {
      expect(text).toContain(`- ${item}`);
    }
  });
});
