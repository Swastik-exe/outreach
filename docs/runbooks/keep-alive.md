# Render keep-alive

Render's free web service sleeps after inactivity. Configure UptimeRobot or
cron-job.org to GET the backend health endpoint every 10 minutes:

`https://outreach-u35s.onrender.com/actuator/health/readiness`

The existing 30-minute detector reports missing or stale daily job records.
It does not replay missed jobs, and startup catch-up is not implemented.
