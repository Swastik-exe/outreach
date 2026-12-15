import { NextRequest, NextResponse } from 'next/server';

function getCsp(nonce: string): string {
  const apiUrl =
    process.env.NEXT_PUBLIC_API_URL ??
    (process.env.NODE_ENV === 'development'
      ? 'http://localhost:8080/api/v1'
      : 'https://outreach-u35s.onrender.com/api/v1');
  const apiOrigin = new URL(apiUrl).origin;
  const devSources =
    process.env.NODE_ENV === 'development'
      ? " 'unsafe-eval' ws://localhost:3000"
      : '';

  return [
    "default-src 'self'",
    `script-src 'self' 'nonce-${nonce}' 'strict-dynamic' https://challenges.cloudflare.com${devSources}`,
    "style-src 'self' 'unsafe-inline'",
    "img-src 'self' data: blob: https://vercel.com https://*.sentry.io",
    "font-src 'self' data:",
    `connect-src 'self' ${apiOrigin} https://*.sentry.io https://challenges.cloudflare.com${process.env.NODE_ENV === 'development' ? ' ws://localhost:3000' : ''}`,
    "frame-src 'self' https://challenges.cloudflare.com",
    "frame-ancestors 'none'",
    "base-uri 'self'",
    "form-action 'self' https://accounts.google.com",
    "object-src 'none'",
  ].join('; ');
}

export function middleware(request: NextRequest) {
  const nonceBytes = crypto.getRandomValues(new Uint8Array(16));
  const nonce = btoa(String.fromCharCode(...nonceBytes));
  const csp = getCsp(nonce);
  const requestHeaders = new Headers(request.headers);
  requestHeaders.set('Content-Security-Policy', csp);
  requestHeaders.set('x-nonce', nonce);

  const response = NextResponse.next({
    request: { headers: requestHeaders },
  });
  response.headers.set('Content-Security-Policy', csp);
  return response;
}

export const config = {
  matcher: ['/((?!_next/static|_next/image|favicon.ico).*)'],
};
