'use client';

import Link from 'next/link';
import { useRouter } from 'next/navigation';
import { useCallback, useEffect, useState } from 'react';
import { api } from '@/lib/api';
import { useAuth } from '@/context/auth';
import type { AiConsentResponse, ForwardingAddressResponse, InboxAutopilotResponse } from '@/lib/types';
import { ApplicationSkeleton } from '@/components/tracker/ApplicationSkeleton';
import { ErrorState } from '@/components/tracker/TrackerStates';
import { cn } from '@/lib/utils';

export default function SettingsPage() {
  const router = useRouter();
  const { logout } = useAuth();
  const [address, setAddress] = useState<ForwardingAddressResponse | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [copied, setCopied] = useState(false);
  const [deleting, setDeleting] = useState(false);
  const [toast, setToast] = useState('');
  const [toastTone, setToastTone] = useState<'ok' | 'info'>('ok');
  const [aiConsent, setAiConsent] = useState<AiConsentResponse | null>(null);
  const [consentBusy, setConsentBusy] = useState(false);
  const [autopilot, setAutopilot] = useState(false);
  const [autopilotBusy, setAutopilotBusy] = useState(false);

  const load = useCallback(async () => {
    setLoading(true);
    setError(null);
    const [forwardingResult, consentResult, autopilotResult] = await Promise.all([
      api.get<ForwardingAddressResponse>('/settings/forwarding'),
      api.get<AiConsentResponse>('/account/ai-consent'),
      api.get<InboxAutopilotResponse>('/account/inbox-autopilot'),
    ]);
    if (!forwardingResult.success || !forwardingResult.data) {
      setError(forwardingResult.error ?? 'Could not load your forwarding address.');
      setLoading(false);
    } else {
      setAddress(forwardingResult.data);
      setLoading(false);
    }
    if (consentResult.success && consentResult.data) {
      setAiConsent(consentResult.data);
    }
    if (autopilotResult.success && autopilotResult.data) {
      setAutopilot(autopilotResult.data.enabled);
    }
  }, []);

  useEffect(() => {
    load();
  }, [load]);

  async function updateAiConsent(consent: boolean) {
    setConsentBusy(true);
    const res = await api.put<AiConsentResponse>('/account/ai-consent', { consent });
    if (res.success && res.data) {
      setAiConsent(res.data);
      setToastTone('ok');
      setToast(consent ? 'External AI consent enabled' : 'External AI consent withdrawn');
      setTimeout(() => setToast(''), 2600);
    } else {
      setToastTone('info');
      setToast(res.error ?? 'Could not update AI consent.');
      setTimeout(() => setToast(''), 2800);
    }
    setConsentBusy(false);
  }

  async function updateInboxAutopilot(enabled: boolean) {
    setAutopilotBusy(true);
    const res = await api.put<InboxAutopilotResponse>(
      '/account/inbox-autopilot',
      { enabled },
    );
    if (res.success && res.data) {
      setAutopilot(res.data.enabled);
      setToastTone('ok');
      setToast(enabled ? 'Inbox autopilot enabled' : 'Inbox autopilot disabled');
      setTimeout(() => setToast(''), 2600);
    } else {
      setToastTone('info');
      setToast(res.error ?? 'Could not update inbox autopilot.');
      setTimeout(() => setToast(''), 2800);
    }
    setAutopilotBusy(false);
  }

  async function copyAddress() {
    if (!address?.address) return;
    try {
      await navigator.clipboard.writeText(address.address);
    } catch {
      const el = document.createElement('textarea');
      el.value = address.address;
      document.body.appendChild(el);
      el.select();
      document.execCommand('copy');
      document.body.removeChild(el);
    }
    setCopied(true);
    setToastTone('ok');
    setToast('Forwarding address copied');
    setTimeout(() => {
      setCopied(false);
      setToast('');
    }, 2200);
  }

  async function deleteAccount() {
    const typed = window.prompt(
      'This permanently deletes your account and all your data — resumes, applications, scores, and subscription. This cannot be undone.\n\nType DELETE to confirm.',
    );
    if (typed == null) return;
    if (typed.trim().toUpperCase() !== 'DELETE') {
      setToastTone('info');
      setToast('Deletion cancelled — you must type DELETE to confirm.');
      setTimeout(() => setToast(''), 2600);
      return;
    }
    setDeleting(true);
    const res = await api.del('/account');
    if (!res.success) {
      setDeleting(false);
      setToastTone('info');
      setToast(res.error ?? 'Could not delete your account. Please try again.');
      setTimeout(() => setToast(''), 2800);
      return;
    }
    await logout();
    router.replace('/?deleted=1');
  }

  return (
    <div className="w-full max-w-settings mx-auto flex flex-col gap-4">
      <header>
        <h1 className="font-space font-semibold text-[21px] text-text">Settings</h1>
        <p className="text-[13px] text-dim mt-0.5">
          Account, forwarding, and account deletion — the essentials only
        </p>
        <Link
          href="/settings/billing"
          className="mt-2 inline-flex text-sm text-primary-lt hover:underline focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-primary rounded"
        >
          Billing &amp; usage →
        </Link>
      </header>

      <section aria-label="Email forwarding" className="bg-card border border-border rounded-2xl px-[22px] py-5">
        <div className="flex items-center gap-2.5 flex-wrap">
          <h2 className="font-space font-semibold text-[15px] m-0">Email forwarding</h2>
          {address && !loading && !error && (
            <span className="inline-flex items-center gap-1.5 px-2.5 py-0.5 rounded-full bg-success/10 border border-success/30 text-[11.5px] font-semibold text-success-lt">
              <span aria-hidden="true" className="w-1.5 h-1.5 rounded-full bg-success" />
              Working
            </span>
          )}
        </div>
        <p className="mt-2 text-[13.5px] text-muted max-w-[64ch] text-pretty">
          Forward any application confirmation to your private address. We create a Tracker draft for you to approve — nothing is added without you. We never read your inbox. Subject and body text may be sent to third-party AI (Gemini or Groq) to parse company/role when those services are configured; otherwise we use local heuristics.
        </p>

        {loading && (
          <div className="mt-4">
            <ApplicationSkeleton />
          </div>
        )}

        {!loading && error && (
          <div className="mt-4">
            <ErrorState message={error} onRetry={load} />
          </div>
        )}

        {!loading && address && (
          <div className="mt-3.5 flex gap-2.5 flex-wrap items-stretch">
            <code
              id="forwarding-address"
              className="flex-1 min-w-[260px] flex items-center px-3.5 h-12 rounded-[11px] bg-surface border border-border font-mono text-[13.5px] text-teal overflow-auto whitespace-nowrap"
            >
              {address.address}
            </code>
            <button
              type="button"
              onClick={copyAddress}
              className={btnPrimary}
              aria-live="polite"
            >
              {copied ? 'Copied' : 'Copy address'}
            </button>
          </div>
        )}

        {!loading && address && (
          <p className="text-xs text-dim mt-2.5">
            Tip: set a filter in your mail app — from:(no-reply) subject:(application) → forward. One minute, then it&apos;s automatic.
          </p>
        )}
      </section>

      <section aria-label="AI resume analysis consent" className="bg-card border border-border rounded-2xl px-[22px] py-5">
        <h2 className="font-space font-semibold text-[15px] m-0 mb-1.5">AI resume analysis</h2>
        <p className="text-[13.5px] text-muted text-pretty max-w-[70ch]">
          External analysis sends redacted resume text to Google Gemini or Groq.
          Personal details are replaced first. Without consent, Outreach uses the local rule-based analyzer.
          You can withdraw consent at any time.
        </p>
        <div className="mt-3.5 flex items-center justify-between gap-3 flex-wrap">
          <span className="text-sm font-semibold text-text">
            {aiConsent?.consented ? 'External AI enabled' : 'Basic analysis only'}
          </span>
          <button
            type="button"
            role="switch"
            aria-checked={Boolean(aiConsent?.consented)}
            disabled={consentBusy || !aiConsent}
            onClick={() => updateAiConsent(!aiConsent?.consented)}
            className="min-h-11 px-4 rounded-[10px] border border-border bg-surface text-text text-[13px] font-semibold hover:border-primary/50 disabled:opacity-60"
          >
            {consentBusy ? 'Saving…' : aiConsent?.consented ? 'Withdraw consent' : 'Allow external AI'}
          </button>
        </div>
      </section>

      <section aria-label="Inbox autopilot" className="bg-card border border-border rounded-2xl px-[22px] py-5">
        <h2 className="font-space font-semibold text-[15px] m-0 mb-1.5">Inbox autopilot</h2>
        <p className="text-[13.5px] text-muted text-pretty max-w-[70ch]">
          When enabled, high-confidence forwarded application emails can create or update your own
          tracker entries. Outreach never sends email to employers or recruiters.
        </p>
        <div className="mt-3.5 flex items-center justify-between gap-3 flex-wrap">
          <span className="text-sm font-semibold text-text">
            {autopilot ? 'Autopilot enabled' : 'Autopilot off'}
          </span>
          <button
            type="button"
            role="switch"
            aria-checked={autopilot}
            disabled={autopilotBusy}
            onClick={() => updateInboxAutopilot(!autopilot)}
            className="min-h-11 px-4 rounded-[10px] border border-border bg-surface text-text text-[13px] font-semibold hover:border-primary/50 disabled:opacity-60"
          >
            {autopilotBusy ? 'Saving…' : autopilot ? 'Turn off' : 'Turn on'}
          </button>
        </div>
      </section>

      <section aria-label="Privacy and data" className="bg-card border border-border rounded-2xl px-[22px] py-5">
        <h2 className="font-space font-semibold text-[15px] m-0 mb-1.5">Privacy &amp; data</h2>
        <div className="flex gap-3.5 items-center py-3 flex-wrap">
          <span className="flex-1 min-w-[240px]">
            <span className="block text-sm font-semibold text-text">Export my data</span>
            <span className="block text-[12.5px] text-dim text-pretty">
              Full export (JSON + CSV) is on the roadmap — not available yet
            </span>
          </span>
          <button
            type="button"
            disabled
            title="Coming soon"
            aria-disabled="true"
            className="shrink-0 min-h-11 px-3.5 rounded-[9px] border border-border bg-transparent text-dim text-[13px] font-semibold cursor-not-allowed opacity-70"
          >
            Coming soon
          </button>
        </div>
        <div className="flex gap-3.5 items-center py-3 border-t border-inner flex-wrap">
          <span className="flex-1 min-w-[240px]">
            <span className="block text-sm font-semibold text-error">Delete account</span>
            <span className="block text-[12.5px] text-dim text-pretty">
              Permanently removes your account and all data. This can&apos;t be undone.
            </span>
          </span>
          <button
            type="button"
            onClick={deleteAccount}
            disabled={deleting}
            className="shrink-0 min-h-11 px-3.5 rounded-[9px] border border-error/40 bg-transparent text-error text-[13px] font-semibold hover:bg-error/10 transition-colors disabled:opacity-60 disabled:cursor-not-allowed focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-error"
          >
            {deleting ? 'Deleting…' : 'Delete account'}
          </button>
        </div>
      </section>

      {toast && (
        <div
          role="status"
          className="fixed left-1/2 -translate-x-1/2 bottom-[calc(20px+env(safe-area-inset-bottom))] z-[70] flex items-center gap-2 bg-card border border-border rounded-xl px-4 py-2.5 text-[13.5px] font-medium text-text"
        >
          {toastTone === 'ok' ? (
            <svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="#10B981" strokeWidth="2.2" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
              <path d="M4.5 12.5l5 5L19.5 7" />
            </svg>
          ) : (
            <svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="#A78BFA" strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
              <path d="M12 8v5 M12 16.5v.01 M12 21a9 9 0 1 0 0-18 9 9 0 0 0 0 18Z" />
            </svg>
          )}
          {toast}
        </div>
      )}
    </div>
  );
}

const btnPrimary = cn(
  'inline-flex items-center justify-center h-12 px-[18px] rounded-[11px] text-[13.5px] font-semibold shrink-0',
  'bg-primary text-white hover:bg-primary-hover transition-colors',
  'focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-primary',
);
