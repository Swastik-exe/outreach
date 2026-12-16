import { describe, expect, it } from 'vitest';
import { API_BASE_URL, SUPPORT_EMAIL } from './config';

describe('frontend config', () => {
  it('exposes exactly one API base URL', () => {
    expect(API_BASE_URL).toBeTruthy();
    expect(API_BASE_URL).toMatch(/^https?:\/\//);
  });

  it('does not expose an operator placeholder', () => {
    expect(SUPPORT_EMAIL ?? '').not.toContain('NEXT_PUBLIC_SUPPORT_EMAIL');
  });
});
