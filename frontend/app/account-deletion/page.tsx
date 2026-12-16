import { SUPPORT_EMAIL } from '@/lib/config';

export default function AccountDeletionPage() {
  return (
    <main className="mx-auto max-w-[760px] px-5 py-12 text-text">
      <h1 className="font-space text-3xl font-semibold">Delete your account</h1>
      <p className="mt-4 text-muted">
        Sign in to Outreach, open Settings, then choose Delete account and type DELETE
        to confirm. Deletion removes account-owned resumes, applications, profile,
        skills, scores, notifications and sessions.
      </p>
      <p className="mt-4 text-muted">
        If you cannot sign in, request deletion by contacting support
        {SUPPORT_EMAIL ? (
          <>
            {' '}at{' '}
            <a className="text-primary-lt underline" href={`mailto:${SUPPORT_EMAIL}`}>
              {SUPPORT_EMAIL}
            </a>
            .
          </>
        ) : (
          '. If you cannot sign in, use the account deletion support shown in Settings.'
        )}
      </p>
      <h2 className="mt-8 font-space text-xl font-semibold">What remains</h2>
      <p className="mt-2 text-muted">
        Some payment and audit records may be retained as anonymized compliance records
        under the applicable legal retention period.
      </p>
    </main>
  );
}
