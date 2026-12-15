export default function TermsPage() {
  return (
    <main className="mx-auto max-w-[760px] px-5 py-12 text-text">
      <h1 className="font-space text-3xl font-semibold">Terms</h1>
      <p className="mt-4 text-muted">
        Outreach provides career tracking and resume-readiness tools for informational
        purposes. It does not guarantee interviews, placements, employer responses,
        score improvements or hiring outcomes.
      </p>
      <h2 className="mt-8 font-space text-xl font-semibold">User responsibilities</h2>
      <p className="mt-2 text-muted">
        Users are responsible for forwarded email content, recruiter communication,
        application submissions and account security. Outreach never automatically
        submits applications or sends recruiter email.
      </p>
      <h2 className="mt-8 font-space text-xl font-semibold">Payments</h2>
      <p className="mt-2 text-muted">
        Paid features are handled through Razorpay. Cancellation and refund terms
        apply according to the plan shown during checkout.
      </p>
      <p className="mt-8 text-sm text-dim">
        These terms are not legal advice.
      </p>
    </main>
  );
}
