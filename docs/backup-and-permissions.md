# Permissions and backup

Assessment made in Phase 3 of `roadmap.md`. No secret value is recorded here.

## Database modes

| Mode | Command | Data |
|------|---------|------|
| Dev (default) | `./scripts/reset-db.sh` | No named volume. Every run removes the container and its anonymous volume (`docker rm -v`), erasing all data. A named volume is not touched. |
| Persistent (prod) | `./scripts/reset-db.sh --persist` | Volume `postgres-cli-data`. The container is recreated and the data stays. |
| Persistent, from scratch | `./scripts/reset-db.sh --persist --wipe` | Deletes the volume and recreates it empty. Total data loss. |

Before destroying data (dev mode with an existing container, or `--wipe`) the script prints the impact and asks `[y/N]`. Without a terminal it refuses unless `--yes` is given. `CLI_DB_CONTAINER`, `CLI_DB_VOLUME` and `CLI_DB_PORT` override the names and port, so the script can be exercised against a throwaway container.

In persistent mode, the user and password only take effect when the volume is created. To change the password later (see [`security-rotation.md`](security-rotation.md)), use `ALTER USER` inside the container or recreate with `--wipe`.

## Permissions

| Resource | Rule | Enforcement |
|----------|------|-------------|
| PostgreSQL port | Only on `127.0.0.1`. | `scripts/reset-db.sh` publishes `127.0.0.1:5432`; it used to be `0.0.0.0`, reachable on the local network. |
| Database user | The application and Flyway use the same user, which is the container's superuser. | **Accepted risk**: single-user local database. Separating a runtime role without DDL would require two credentials; reassess if the database becomes shared or remote. |
| `CLI_STORAGE_PATH` | Only the owner has access (`700`). | `AdminPathsValidator` fails at start-up if group or others have any permission; when it creates the directory, it uses `700`. Fix with `chmod 700 "$CLI_STORAGE_PATH"`. |
| `CLI_FILES_PATH` | Read-only for the application; must not be writable by group or others. | Validated at start-up (`chmod go-w`). |
| `.env` | `600`. | Ignored by Git. Check with `stat -c %a .env`. |
| Backups | `600`, in the `backups/` directory (ignored by Git). | `scripts/backup.sh` uses `umask 077`. |

The permission check only applies to POSIX file systems; on others it is skipped.

## Backup

The application state lives in three places, and all three are needed to restore:

1. **Database** (`cli`): `./scripts/backup.sh` produces `cli-db-<date>.dump` with `pg_dump --format=custom`.
2. **Documents** (`CLI_STORAGE_PATH`): `./scripts/backup.sh` produces `cli-storage-<date>.tar.gz`. The files live outside the database, so a dump alone leaves the documents orphaned.
3. **Key** (`CLI_CRYPTO_KEY` in `.env`): it is **not** part of the backup. Without it, the secrets in the `secret` table cannot be decrypted. Keep the `.env` in a password manager or on encrypted media, separate from the dumps.

Recommended strategy for persistent mode:

- Run `./scripts/backup.sh` before every version upgrade, before any `--wipe`, and periodically (for example weekly, via cron).
- Keep at least one encrypted copy off the machine (the dumps contain encrypted secrets and personal data).
- Test the restore from time to time: `docker exec -i postgres-cli pg_restore -U "$CLI_DB_USERNAME" -d cli --clean --if-exists < backups/cli-db-<date>.dump` and `tar -xzf backups/cli-storage-<date>.tar.gz -C "$CLI_STORAGE_PATH"`.
- Retention and rotation of the files in `backups/` are manual; there is no automation.

In dev mode the data is disposable and the backup is optional.

## Verification

`scripts/reset-db.sh` was run against a throwaway container, volume and port (never the real ones): data survives `--persist` recreation; `--wipe` without `--yes` and without a terminal is refused; dev mode drops the data, keeps named volumes and leaves no anonymous volume behind; `--wipe --yes` recreates the volume empty. Readiness is checked with `pg_isready` (30 s timeout) instead of a fixed sleep. The interactive `[y/N]` prompt itself was not exercised (only the non-terminal refusal). `scripts/backup.sh` was only checked with `bash -n`.

Volumes orphaned by older runs (made before `docker rm -v`) may remain: list them with `docker volume ls -f dangling=true` and remove with `docker volume prune` after checking they are disposable.
