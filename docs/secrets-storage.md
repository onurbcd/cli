# Secrets storage

Phase 3 of `roadmap.md`. No secret value is recorded here.

## Current format

`secret.password` stores `v2:` + Base64(IV ‖ ciphertext ‖ tag), encrypted with **AES-256-GCM**:

- key: `CLI_CRYPTO_KEY`, Base64 of 32 random bytes (`openssl rand -base64 32`); the application does not start if it is missing or invalid;
- 12-byte IV, **random on every encryption** (the same text yields different values);
- 128-bit tag: a tampered value or wrong key fails decryption with `ApiException(CRYPTO)`, without exposing content;
- limit: the column is `varchar(255)`, which fits passwords of up to ~160 UTF-8 bytes.

## Why it changed

The previous format was AES/CBC/PKCS5 with a fixed IV (`CLI_CRYPTO_KEY2`): deterministic (reveals equal passwords), no integrity check, and with the key published in the history (see [`security-rotation.md`](security-rotation.md)).

## Migration

Decision: **clean cut**. The data was disposable and the database has already been recreated, so the old format is not read; values without the `v2:` prefix are rejected with `Crypto error: unsupported secret format`.

Steps for anyone with an old database:

1. Generate the new key and set `CLI_CRYPTO_KEY` in `.env`; remove `CLI_CRYPTO_KEY1` and `CLI_CRYPTO_KEY2`.
2. Run `./scripts/reset-db.sh` (erases all data) and register the secrets again.

If old data ever needs to be preserved: decrypt each row with the old key/IV (AES/CBC/PKCS5) and rewrite it with the new version in a single transaction, from a temporary utility, and then remove it. The `v2:` prefix makes it possible to tell already migrated rows apart and to resume the process safely. Take a backup first.
