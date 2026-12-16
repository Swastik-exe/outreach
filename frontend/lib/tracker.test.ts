import { describe, expect, it } from 'vitest';
import { APP_STATUSES, TERMINAL_STATUSES, getStatusMeta, fmtDate } from './tracker';

describe('tracker utilities', () => {
  it('contains the backend status enum values', () => {
    expect(APP_STATUSES).toContain('applied');
    expect(APP_STATUSES).toContain('offer_received');
  });

  it('marks terminal statuses explicitly', () => {
    expect(TERMINAL_STATUSES.has('offer_accepted')).toBe(true);
    expect(TERMINAL_STATUSES.has('applied')).toBe(false);
  });

  it('returns a usable unknown-status fallback', () => {
    expect(getStatusMeta('custom_status').label).toBe('custom status');
  });

  it('formats missing dates safely', () => {
    expect(fmtDate(null)).toBe('—');
  });
});
