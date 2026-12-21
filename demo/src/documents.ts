import type { Browser } from 'playwright';
import type { EventPlan } from './event.js';
import { organizer } from './people.js';

export interface SampleDocument {
  fileName: string;
  buffer: Buffer;
}

const DAY_MS = 24 * 60 * 60 * 1000;

const styles = `
  body { font: 14px/1.5 Helvetica, Arial, sans-serif; margin: 48px; color: #111; }
  h1 { font-size: 24px; margin: 0 0 4px; }
  .sample { color: #b00020; font-weight: bold; margin: 0 0 24px; }
  table { border-collapse: collapse; width: 100%; }
  th, td { text-align: left; padding: 8px 12px; border: 1px solid #999; }
  th { width: 32%; background: #f0f0f0; }
  svg { border: 1px solid #999; width: 100%; }
`;

const shift = (date: string, days: number) =>
  new Date(new Date(`${date}T00:00:00Z`).getTime() + days * DAY_MS).toISOString().slice(0, 10);

function page(title: string, body: string): string {
  return `<!doctype html><html lang="en"><head><meta charset="utf-8"><title>${title}</title>
    <style>${styles}</style></head><body>
    <h1>${title}</h1><p class="sample">SAMPLE: fictional data made for a demo</p>${body}</body></html>`;
}

function certificate(plan: EventPlan, city: string): string {
  const rows = [
    ['Insured', organizer.name],
    ['Certificate holder', `City of ${city}, Permit Desk`],
    ['Event', `${plan.name}, ${plan.venue}, ${plan.date}`],
    ['Policy period', `${shift(plan.date, -60)} to ${shift(plan.date, 300)}`],
    ['General liability', '$1,000,000 per occurrence'],
  ];
  const cells = rows.map(([name, value]) => `<tr><th>${name}</th><td>${value}</td></tr>`);
  return page('Certificate of insurance', `<table>${cells.join('')}</table>`);
}

function sitePlan(plan: EventPlan): string {
  const booths = [60, 150, 240, 330, 420, 510, 600]
    .map((x) => `<rect x="${x}" y="40" width="70" height="40" fill="#c8e6c9" stroke="#2e7d32"/>`)
    .join('');
  const svg = `<svg viewBox="0 0 760 240" role="img" aria-label="Site plan">
    <rect x="20" y="100" width="720" height="60" fill="#eeeeee"/>
    <text x="30" y="135" font-size="16">${plan.venue}</text>
    ${booths}
    <text x="60" y="30" font-size="14">Food vendor booths</text>
    <rect x="300" y="180" width="160" height="40" fill="#bbdefb" stroke="#1565c0"/>
    <text x="318" y="205" font-size="14">Stage and sound</text>
    <rect x="600" y="180" width="100" height="40" fill="#ffcdd2" stroke="#c62828"/>
    <text x="612" y="205" font-size="14">First aid</text>
  </svg>`;
  return page('Site plan', `<p>${plan.name}, ${plan.date}</p>${svg}`);
}

function routeMap(plan: EventPlan): string {
  const svg = `<svg viewBox="0 0 760 240" role="img" aria-label="Route map">
    <rect x="20" y="100" width="720" height="40" fill="#ffe0b2" stroke="#e65100"/>
    <text x="260" y="126" font-size="16">${plan.venue}: closed to traffic</text>
    <path d="M 20 40 L 740 40" stroke="#1565c0" stroke-width="4" stroke-dasharray="12 8"/>
    <text x="260" y="30" font-size="14">Detour north</text>
    <rect x="20" y="92" width="14" height="56" fill="#c62828"/>
    <rect x="726" y="92" width="14" height="56" fill="#c62828"/>
    <text x="40" y="180" font-size="14">Barricade at each end</text>
  </svg>`;
  return page('Route map', `<p>Road closure for ${plan.name}, ${plan.date}</p>${svg}`);
}

const builders: Record<string, (plan: EventPlan, city: string) => string> = {
  'Certificate of insurance': certificate,
  'Site plan': sitePlan,
  'Route map': routeMap,
};

/** A PDF for the document the app asks for, named by its label there. */
export async function makeDocument(
  browser: Browser,
  label: string,
  plan: EventPlan,
  city: string,
): Promise<SampleDocument> {
  const build = builders[label];
  if (!build) {
    throw new Error(`The app asks for a document the demo has no sample for: ${label}`);
  }
  const context = await browser.newContext();
  try {
    const page = await context.newPage();
    await page.setContent(build(plan, city));
    const buffer = await page.pdf({ format: 'Letter', printBackground: true });
    return {
      fileName: `${label.toLowerCase().replaceAll(' ', '-')}.pdf`,
      buffer,
    };
  } finally {
    await context.close();
  }
}
