# Credential and key rotation assessment

Assessment made in Phase 3 of `roadmap.md`. No secret value is recorded here.

## Situation

- The `onurbcd/cli` repository is **public** on GitHub.
- Commit `a9c85e2` (2023-11-24) put `admin.crypto.key1` (AES key) and `admin.crypto.key2` (IV) in `application.yml`. Database credentials appeared in `application.yml` and `scripts/reset-db.sh` up to commit `1262c38`, which moved them to `.env`.
- Removing the values from the code does not remove them from the history. Anyone with access to the repository can recover them.
- On 2026-11-27, the local `.env` still used the **same key and the same IV** present in the history. The database password could not be compared reliably.

## Premise

The data in the database can be erased. Therefore the rotation does not need to preserve or migrate records: change the value in `.env` and recreate the database.

## Decisions

| Item | Decision | Reason |
|------|----------|--------|
| `CLI_DB_PASSWORD` | **Rotate** | The old value is public. Just change it in `.env` and recreate the database with `./scripts/reset-db.sh`. |
| `CLI_CRYPTO_KEY1` / `CLI_CRYPTO_KEY2` | **Rotate** | Compromised: they decrypt everything in `secret`. Since the data is disposable, there is no re-encryption; the old records are erased by the reset. |
| Secrets stored in the `secret` table | **Change at the originating services** | If the database or a dump has left the machine, the content is readable with the public keys. |
| Rewrite the history (`git filter-repo`) | **Do not do it** | Exposed values may already have been copied; only rotation solves it. Rewriting would break clones with no real gain. |

## Procedure

1. Generate new values: database password, AES key (`openssl rand -base64 32`).
2. Update `CLI_DB_PASSWORD` and `CLI_CRYPTO_KEY` (Base64 of 32 bytes; see [`secrets-storage.md`](secrets-storage.md)) in `.env`.
3. Run `./scripts/reset-db.sh`. This removes the `postgres-cli` container and creates another one with the new password. Since the script does not use a volume, **all data is lost**, including the records encrypted with the old keys.
4. Start the application; Flyway recreates the schema.
5. Change at the originating services the real secrets that went through the app.

The migration to authenticated encryption (next item of Phase 3) does not need to convert old data. The new version just has to use the new key. If there is ever data that must survive an algorithm change, it will have to be decrypted with the old key and encrypted again in a single transaction.
