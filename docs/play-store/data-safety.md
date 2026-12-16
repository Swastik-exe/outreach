# Play Data Safety draft

- **Account and profile:** email, password hash, profile fields and skills.
- **Resumes:** PDF files and extracted text.
- **Applications:** company, role, dates, status, recruiter details and timeline.
- **Forwarded email:** parsed company/role signals and temporary webhook payload.
- **Payments:** Razorpay payment/subscription identifiers.
- **Sharing:** External AI providers Gemini/Groq receive redacted resume text or eligible forwarded-email content only with AI consent.
- **Storage:** Cloudflare R2 stores resume files.
- **Email:** Resend sends verification/reset/notification email.
- **Observability:** Sentry receives masked backend/client error events.
- **In transit:** HTTPS/TLS.
- **Not sold:** Outreach does not sell personal data.
- **Deletion:** Account deletion is available in Settings and via the public `/account-deletion` instructions page. Configure `NEXT_PUBLIC_SUPPORT_EMAIL` before publishing so users who cannot sign in can request deletion.
