import { defineConfig, devices } from '@playwright/test';
import { FRONT } from './apoyo/entorno';

export default defineConfig({
  testDir: './tests',
  fullyParallel: false,
  workers: 1,
  retries: 0,
  timeout: 60_000,
  reporter: [['list'], ['html', { open: 'never' }]],
  use: {
    baseURL: FRONT,
    locale: 'es-AR',
    timezoneId: 'America/Argentina/Buenos_Aires',
    trace: 'retain-on-failure',
    screenshot: 'only-on-failure',
  },
  projects: [
    { name: 'usuarios', testMatch: /usuarios\.setup\.ts/ },
    {
      name: 'flujos',
      testMatch: /.*\.spec\.ts/,
      dependencies: ['usuarios'],
      use: { ...devices['Desktop Chrome'] },
    },
  ],
});
