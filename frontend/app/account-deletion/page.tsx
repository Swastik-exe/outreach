const supportEmail = process.env.NEXT_PUBLIC_SUPPORT_EMAIL;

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
        {supportEmail ? (
          <>
            {' '}at{' '}
            <a className="text-primary-lt underline" href={`mailto:${supportEmail}`}>
              {supportEmail}
            </a>
            .
          </>
        ) : (
          '. The service operator must configure NEXT_PUBLIC_SUPPORT_EMAIL before publishing this page.'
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
