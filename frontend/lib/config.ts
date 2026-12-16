const LIVE_API_URL = 'https://outreach-u35s.onrender.com/api/v1';
const configuredApiUrl =
  typeof process !== 'undefined'
    ? process.env.NEXT_PUBLIC_API_URL
    : undefined;

export const API_BASE_URL =
  configuredApiUrl
  || (process.env.NODE_ENV === 'development'
    ? 'http://localhost:8080/api/v1'
    : LIVE_API_URL);

export const SUPPORT_EMAIL =
  typeof process !== 'undefined'
    ? process.env.NEXT_PUBLIC_SUPPORT_EMAIL?.trim() || null
    : null;
