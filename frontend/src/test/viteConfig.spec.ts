import { readFileSync } from 'node:fs';
import { resolve } from 'node:path';
import { describe, expect, it } from 'vitest';

describe('vite config', () => {
  it('proxies api requests to the local backend during development', () => {
    const configSource = readFileSync(resolve(__dirname, '../../vite.config.ts'), 'utf8');

    expect(configSource).toContain("'/api'");
    expect(configSource).toContain("target: 'http://localhost:8080'");
    expect(configSource).toContain('changeOrigin: true');
  });
});
