# First production deploy

1. Run CI and verify backend/frontend builds are green.
2. Back up the PostgreSQL database with `pg_dump`.
3. Set required Render environment variables and Vercel `NEXT_PUBLIC_API_URL` plus `NEXT_PUBLIC_SUPPORT_EMAIL`.
4. Merge to `main`; do not push from this branch.
5. Watch Flyway logs and `/api/v1/meta/build` until the commit matches.
6. Smoke health/readiness, login, privacy, terms and account deletion.
7. Check `/admin` automation rows on the next morning.
8. Rollback uses the previous Render deployment and Vercel instant rollback.
   Database migrations are forward-only and the database is not restored unless
   separately approved.
