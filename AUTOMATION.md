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
| Stale score recompute | Daily 02:00 IST | Recomputes dirty career scores | JobRun SUCCESS | JobRun FAILED + failure counter + alert | `/api/v1/admin/automation`, `job_runs` |
| Score history snapshot | Daily 02:30 IST | Writes daily score history | JobRun SUCCESS | JobRun FAILED + failure counter + alert | `job_runs`, career history |
| Cohort recompute | Daily 02:30 IST | Recomputes cohort stats | JobRun SUCCESS | JobRun FAILED + failure counter + alert | `cohort_stats.computed_at` |
| Draft purge | Daily 02:30 IST | Purges old resolved draft payloads | JobRun SUCCESS | JobRun FAILED + failure counter + alert | `drafts` and `job_runs` |
| Subscription expiry | Daily 03:15 IST | Expires past subscriptions | No active past-period subscription | JobRun FAILED + failure counter + alert | `subscriptions`, `job_runs` |
| Auth purge | Daily 03:45 IST | Purges expired auth artifacts | JobRun SUCCESS | JobRun FAILED + failure counter + alert | auth tables and `job_runs` |
| Follow-up reminders | Daily 09:00 IST | Generates Gmail follow-up drafts | Idempotent Redis key set once | JobRun FAILED + failure counter + alert | notification and Redis key |
| Weekly digest | Monday 07:00 IST | Creates in-app digest/placement nudge | JobRun SUCCESS (no item assertion yet) | JobRun FAILED + failure counter + alert | notifications and `job_runs` |
| Job-run purge | Daily 03:50 IST | Deletes job runs older than 90 days | Retention delete completed | JobRun FAILED + failure counter + alert | `job_runs` |
| Missed-run detector | Every 30 minutes | Reports stale/missing daily job records; does not replay the missed job | Detector JobRun SUCCESS (does not verify each job's SUCCESS status) | Detector FAILED + alert | `job_runs`, alerts |
| Stuck resume retry | Every 15 minutes | Retries pending/failed resume analysis | Resume reaches terminal status or rule fallback | JobRun FAILED after limit + alert | resume status and `job_runs` |
| GitHub stale refresh | Weekly 04:00 IST Sunday | Refreshes connected GitHub data | Last-fetched updated and score stale | JobRun FAILED + failure counter + alert | profile GitHub fields |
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
  `DEAD_LETTER` state after the fourth failure. A due row is atomically claimed
  to prevent repeated retries of the same failure record.
- Retry task closures are held in memory and become available after a job has
  run in the current process. A failure created before a restart may not be
  replayed until that job registers again; startup recovery is not implemented.
- `runWithAssertion` exists, but scheduled tasks do not yet provide outcome
  assertions. `SUCCESS` currently means the task body returned without throwing,
  not that its business outcome was independently verified.
- The missed-run detector reports missing/stale records; it is not catch-up
  execution. Verify these limits before presenting the automation as fully
  unattended or merge-ready.
