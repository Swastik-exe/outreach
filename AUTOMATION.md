# Outreach Automation Proof

## What is automatic and what is one-tap

Outreach automatically maintains the user's own account data and system state:
score recomputation, history snapshots, cohorts, digests, follow-up detection,
inbox drafts, AI fallback, stale refresh, job-run auditing, backups, CI/CD,
security scanning, dependency patch automation, and production monitoring.

Anything that sends a real message to an outside person or company remains
one-tap or draft-only. The server prepares communication, but the user sends
it. This protects recipients and the platform's email reputation. The global
outbound setting gates follow-up reminders, weekly digests, and inbox autopilot.

## Automated processes

| Process | Trigger / schedule | What it does | Success assertion | Failure path | How to verify |
|---|---|---|---|---|---|
| Stale score recompute | Daily 02:00 IST | Recomputes dirty career scores | No stale score older than the run start | FAILED + retry schedule; DEAD_LETTER after attempt 4 | `/api/v1/admin/automation`, `job_runs` |
| Score history snapshot | Daily 02:30 IST | Writes the IST-date snapshot for active scored users | Every active scored user has today's snapshot | FAILED + retry schedule; DEAD_LETTER after attempt 4 | `job_runs`, career history |
| Cohort recompute | Daily 02:30 IST | Recomputes cohort stats | No cohort row predates 00:00 IST today | FAILED + retry schedule; DEAD_LETTER after attempt 4 | `cohort_stats.computed_at` |
| Draft purge | Daily 02:30 IST | Deletes inbound drafts older than the TTL | No draft older than run-start minus TTL | FAILED + retry schedule; DEAD_LETTER after attempt 4 | `inbound_email_drafts`, `job_runs` |
| Subscription expiry | Daily 03:15 IST | Expires past subscriptions | No ACTIVE subscription ended before run start | FAILED + retry schedule; DEAD_LETTER after attempt 4 | `subscriptions`, `job_runs` |
| Auth purge | Daily 03:45 IST | Purges expired auth artifacts | No refresh/verify/reset token expired before run start | FAILED + retry schedule; DEAD_LETTER after attempt 4 | auth tables and `job_runs` |
| Follow-up reminders | Daily 09:00 IST | Generates Gmail follow-up drafts | Every due item has its Redis processed marker when outbound is enabled | FAILED + retry schedule; DEAD_LETTER after attempt 4 | notification and Redis key |
| Weekly digest | Monday 07:00 IST | Creates in-app digest/placement nudge | Completion marker exists for this IST week when outbound is enabled | FAILED + retry schedule; DEAD_LETTER after attempt 4 | marker table, notifications and `job_runs` |
| Job-run purge | Daily 03:50 IST | Deletes job runs older than 90 days | No run older than run-start minus retention | FAILED + retry schedule; DEAD_LETTER after attempt 4 | `job_runs` |
| Missed-run detector | Every 30 minutes | Replays stale, catch-up-eligible jobs under each job's ShedLock | Meta-job; no business assertion | FAILED; never retries itself | `job_runs` |
| Retry sweeper | Every minute | Claims due FAILED rows and resolves job names from the startup registry | Meta-job; no business assertion | FAILED; never retries itself | `job_runs`, admin alert |
| Stuck resume retry | Every 15 minutes | Retries pending/failed resume analysis | No PENDING/FAILED analysis older than the run-start age threshold | FAILED + retry schedule; DEAD_LETTER after attempt 4 | resume status and `job_runs` |
| GitHub stale refresh | Weekly 04:00 IST Sunday | Refreshes up to 50 connected stale GitHub profiles | Processed count equals selected count, or failures appear in `error_summary` | FAILED + retry schedule; DEAD_LETTER after attempt 4 | profile GitHub fields |
| AI fallback | Per resume analysis | Gemini → Groq → rule-based | Valid schema or rule result | Quota refund and failed result | resume `analysis_source/status` |
| AI consent gate | Per external resume call | Blocks external AI until consent exists | Consent timestamp present and PII redacted | Rule-based fallback | account consent API |
| Database backup | Daily 20:41 UTC | Dumps, restores, encrypts and uploads | Restore test and checksum pass | Workflow failure/incident | GitHub Actions, R2 object |
| CI/CD | Push/PR/main | Tests, builds, deploys green code | CI pass; deploy verification pass | Deploy workflow failure | GitHub Actions |
| Dependabot | Dependabot PR | Patch updates queued for merge | Required checks pass | Wider updates remain for review | GitHub PR checks |
| CodeQL/security | Push/PR/weekly | Source/container/dependency analysis | Security workflow green | Security finding blocks applicable gate | GitHub Security/Actions |
| Production watch | Hourly | Deep live smoke test | Readiness and route checks pass | Incident issue opens | Production Watch Actions |

## 7-day unattended verification

| Day | Evidence |
|---|---|
| Day 1 | Check `job_runs` for 8 daily/scheduled processes and recent SUCCESS rows |
| Day 2 | Check `job_runs`, score history, and cohort stats |
| Day 3 | Check follow-up notifications, reminder Redis keys, and missed-run detector |
| Day 4 | Check stuck resume retry and AI fallback status |
| Day 5 | Check GitHub refresh or confirm no stale connected profiles |
| Day 6 | Check backup object/checksum and workflow restore-test |
| Day 7 | Check admin Automation page, heartbeat dashboard, CI history and security workflow |

No daily human check is required while success stays silent. A failure is
recorded in `job_runs`, the Redis failure counter, admin automation health,
email/webhook alert, and optionally heartbeat monitoring.

## Known reliability limits

- Retry timing is 1, 5, and 15 minutes, with four total attempts and a
  `DEAD_LETTER` state after the fourth failure. A due row is atomically claimed;
  the job is resolved from the registry rebuilt at each application startup.
  Dead-letter alerts are claimed durably once per job per hour.
- Startup catch-up runs asynchronously after readiness; the detector also runs
  every 30 minutes. Both skip meta-jobs and jobs whose latest run is awaiting
  retry. Catch-up exclusions: follow-up reminders (Redis-only deduplication),
  weekly digest (no per-user notification idempotency key), and stuck resume
  analysis (repeat analysis may call AI again without an idempotency key).
- The schedule registry contains all scheduled jobs, including the detector and
  retry sweeper. The latter two never catch up or retry themselves.
- The default auth-purge grace is zero hours, preserving existing cleanup
  behavior. Outcome checks use each run's start timestamp so records that cross
  a threshold during execution do not fail the run.

### Reliability configuration

These ISO-8601 duration variables have safe defaults in `application.yml`;
`StartupValidator` rejects invalid or negative values. Set them in local
`.env` or the deployment environment only when an operational change is
intended.

| Variable | Default | Meaning |
|---|---:|---|
| `AUTOMATION_MISSED_RUN_GRACE` | `PT30M` | Catch-up grace; matches detector cadence |
| `AUTOMATION_INBOUND_DRAFT_TTL` | `P14D` | Inbound draft retention |
| `AUTOMATION_JOB_RUN_RETENTION` | `P90D` | Job-run retention |
| `AUTOMATION_STUCK_RESUME_ANALYSIS_AGE` | `PT15M` | Stuck analysis threshold |
| `AUTOMATION_GITHUB_STALE_REFRESH_AGE` | `P7D` | Stale GitHub profile threshold |
| `AUTOMATION_FOLLOW_UP_REMINDER_TTL` | `P7D` | Redis reminder deduplication |
| `AUTOMATION_RETRY_FIRST_DELAY` | `PT1M` | Delay after attempt 1 |
| `AUTOMATION_RETRY_SECOND_DELAY` | `PT5M` | Delay after attempt 2 |
| `AUTOMATION_RETRY_THIRD_DELAY` | `PT15M` | Delay after attempt 3 |
| `AUTH_TOKEN_PURGE_GRACE` | `PT0S` | Existing auth token purge behavior |
