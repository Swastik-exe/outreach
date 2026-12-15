# Encrypted database backups

Configure these GitHub Actions secrets:

- `DATABASE_BACKUP_URL`
- `BACKUP_AGE_RECIPIENT`
- `BACKUP_R2_ACCOUNT_ID`
- `BACKUP_R2_ACCESS_KEY_ID`
- `BACKUP_R2_SECRET_ACCESS_KEY`
- `BACKUP_R2_BUCKET`

The workflow creates a PostgreSQL logical dump, restores it into a
PostgreSQL 16 test service, encrypts it with Age, uploads an SHA-256 checksum
and deletes objects older than 35 days.

## Manual restore test

Run the `Encrypted Database Backup` workflow from GitHub Actions with
`workflow_dispatch`. Confirm the restore-test steps pass and that encrypted
objects appear under the `postgres/` R2 prefix.
