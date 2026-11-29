# Permissions and backup

Assessment made in Phase 3 of `TODO.md`. No secret value is recorded here.

## Database modes

| Mode | Command | Data |
|------|---------|------|
| Dev (default) | `./reset-db.sh` | No volume. Every run erases all data. |
| Persistent (prod) | `./reset-db.sh --persist` | Volume `postgres-cli-data`. The container is recreated and the data stays. |
| Persistent, from scratch | `./reset-db.sh --persist --wipe` | Deletes the volume and recreates it. Total data loss. |

In persistent mode, the user and password only take effect when the volume is created. To change the password later (see [`security-rotation.md`](security-rotation.md)), use `ALTER USER` inside the container or recreate with `--wipe`.

## Permissions

| Resource | Rule | Enforcement |
|----------|------|-------------|
| PostgreSQL port | Only on `127.0.0.1`. | `reset-db.sh` publishes `127.0.0.1:5432`; it used to be `0.0.0.0`, reachable on the local network. |
| Database user | The application and Flyway use the same user, which is the container's superuser. | **Accepted risk**: single-user local database. Separating a runtime role without DDL would require two credentials; reassess if the database becomes shared or remote. |
| `CLI_STORAGE_PATH` | Only the owner has access (`700`). | `AdminPathsValidator` fails at start-up if group or others have any permission; when it creates the directory, it uses `700`. Fix with `chmod 700 "$CLI_STORAGE_PATH"`. |
| `CLI_FILES_PATH` | Read-only for the application; must not be writable by group or others. | Validated at start-up (`chmod go-w`). |
| `.env` | `600`. | Ignored by Git. Check with `stat -c %a .env`. |
| Backups | `600`, in the `backups/` directory (ignored by Git). | `backup.sh` uses `umask 077`. |

The permission check only applies to POSIX file systems; on others it is skipped.

## Backup

The application state lives in three places, and all three are needed to restore:

1. **Database** (`cli`): `./backup.sh` produces `cli-db-<date>.dump` with `pg_dump --format=custom`.
2. **Documents** (`CLI_STORAGE_PATH`): `./backup.sh` produces `cli-storage-<date>.tar.gz`. The files live outside the database, so a dump alone leaves the documents orphaned.
3. **Key** (`CLI_CRYPTO_KEY` in `.env`): it is **not** part of the backup. Without it, the secrets in the `secret` table cannot be decrypted. Keep the `.env` in a password manager or on encrypted media, separate from the dumps.

Recommended strategy for persistent mode:

- Run `./backup.sh` before every version upgrade, before any `--wipe`, and periodically (for example weekly, via cron).
- Keep at least one encrypted copy off the machine (the dumps contain encrypted secrets and personal data).
- Test the restore from time to time: `docker exec -i postgres-cli pg_restore -U "$CLI_DB_USERNAME" -d cli --clean --if-exists < backups/cli-db-<date>.dump` and `tar -xzf backups/cli-storage-<date>.tar.gz -C "$CLI_STORAGE_PATH"`.
- Retention and rotation of the files in `backups/` are manual; there is no automation.

In dev mode the data is disposable and the backup is optional.

## Not verified

`backup.sh` and the new `reset-db.sh` flags passed `bash -n`, but were not run against a real container in this session.
