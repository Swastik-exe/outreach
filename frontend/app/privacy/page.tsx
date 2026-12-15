export default function PrivacyPage() {
  return (
    <main className="mx-auto max-w-[760px] px-5 py-12 text-text">
      <h1 className="font-space text-3xl font-semibold">Privacy</h1>
      <p className="mt-4 text-muted">
        Outreach collects account, profile, resume, application, forwarding-email,
        notification, payment, and audit information needed to provide the service.
      </p>
      <h2 className="mt-8 font-space text-xl font-semibold">AI processing</h2>
      <p className="mt-2 text-muted">
        External resume analysis is disabled until you opt in. When enabled,
        Outreach removes common personal details before text is sent to Google Gemini
        or Groq. You may withdraw consent at any time.
      </p>
      <h2 className="mt-8 font-space text-xl font-semibold">Retention and deletion</h2>
      <p className="mt-2 text-muted">
        Inbound email drafts are cleared after confirmation or discard. Scheduled
        job records are retained for 90 days. Account deletion removes account-owned
        resumes, applications, profile and session data.
      </p>
      <h2 className="mt-8 font-space text-xl font-semibold">Third parties</h2>
      <p className="mt-2 text-muted">
        Payments are processed by Razorpay. Resume files use Cloudflare R2. Verification
        and notification email may use Resend. External AI providers are used only
        when you consent.
      </p>
      <p className="mt-8 text-sm text-dim">
        This summary is not legal advice. Contact the operator before relying on it
        for compliance decisions.
      </p>
    </main>
  );
}
