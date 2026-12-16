import { chromium } from 'playwright';
import { spawn } from 'node:child_process';
import { mkdir } from 'node:fs/promises';

const baseUrl = process.env.PLAYWRIGHT_BASE_URL || 'http://localhost:3000';
const routes = [
  '/', '/login', '/register', '/forgot-password', '/verify-email',
  '/dashboard', '/dashboard/breakdown', '/dashboard/history',
  '/dashboard/cohort', '/tracker', '/tracker/add', '/resume',
  '/resume/00000000-0000-0000-0000-000000000000',
  '/pricing', '/settings', '/settings/billing', '/admin',
];
const widths = [360, 820, 1280];

const server = spawn('npm', ['run', 'dev'], {
  cwd: new URL('../', import.meta.url),
  shell: true,
  stdio: 'ignore',
});

try {
  await new Promise((resolve) => setTimeout(resolve, 5000));
  await mkdir(new URL('../screenshots/', import.meta.url), { recursive: true });
  const browser = await chromium.launch({ headless: true });
  for (const width of widths) {
    const page = await browser.newPage({
      viewport: { width, height: 900 },
      deviceScaleFactor: 1,
    });
    for (const route of routes) {
      const name = route === '/' ? 'home' : route.replace(/[^a-z0-9]+/gi, '-').replace(/^-|-$/g, '');
      try {
        await page.goto(baseUrl + route, { waitUntil: 'networkidle', timeout: 60000 });
        await page.screenshot({
          path: new URL(`../screenshots/${width}-${name}.png`, import.meta.url).pathname,
          fullPage: true,
        });
      } catch (error) {
        console.error(`Screenshot failed: ${width}px ${route}: ${error.message}`);
      }
    }
    await page.close();
  }
  await browser.close();
} finally {
  server.kill();
}
