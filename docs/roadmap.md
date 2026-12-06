# Repository evolution plan

This file tracks the agreed improvements for the repository. The phases are numbered and must be executed in the given order, unless explicitly reprioritized. Mark a task as done (`[x]`) only after implementing it and verifying the result. When resuming work, read this file first and pick the next pending task of the active phase.

## Overall status

- Active phase: **none** (all phases complete)
- Phase 1 was in progress; the items already verified in this migration are ticked below.
- `todo-list` was reviewed and its items were incorporated below; the original file was preserved.

## Phase 1 — Platform and dependency upgrade

Upgrade the set of dependencies and tools before starting the other changes, adopting Java 25 and Spring Boot 4. Verify compatibility across all components, Maven plugins, annotation processors and quality tools.

- [x] Migrate compilation and execution from Java 21 to Java 25; update properties, documentation, CI and IDE/repository configuration where applicable.
- [x] Update all direct and managed transitive dependencies, including Spring Boot to version 4 and Spring Shell to a compatible version.
- [x] Update Maven plugins, Maven Wrapper and auxiliary tools (JaCoCo, Sonar, compiler and annotation processors) to compatible versions.
- [x] Remove explicitly pinned versions when the BOM manages them properly; keep explicit versions only when justified.
- [x] Resolve Jakarta, Hibernate/JPA, QueryDSL, MapStruct, Lombok, Flyway/PostgreSQL and Jackson incompatibilities caused by the upgrade.
- [x] Confirm that build, packaging, migrations and CLI start-up work on the updated platform.
- [x] Record the updated prerequisites and development commands in the README.

## Phase 2 — Automated tests

Execution by checkpoints to make review and independent commits easier:

1. Test infrastructure, isolated configuration, documentation, and base tests for utilities, validators and calendar.
2. Tests for services and domain rules, focusing first on the highest-impact flows.
3. Tests for the Spring Shell commands, including parameters, flows and output.
4. Integration tests with PostgreSQL/Testcontainers, migrations and persistence queries.
5. Progressively raise the JaCoCo thresholds up to 100% of lines and branches of the hand-written production code; exclude only generated code and bootstrap without exercisable domain behavior.

**Resuming:** checkpoint 1 was implemented, but has not been run or verified yet. In the next session, read the `./mvnw test` result reported by the user; fix any failures. If it passes, record the checkpoint as done and start checkpoint 2, covering services and domain rules. The checkpoint 1 files are `pom.xml`, `README.md`, `src/test/resources/application.properties` and the tests in `src/test/java/com/onurbcd/cli/{util,validator,service,persistency/repository}`. Do not tick the Phase 2 tasks below as done before that verification.

- [x] Create unit tests in `src/test/java`, following the production packages and the `*Test` suffix.
- [x] Cover first service rules, validators, converters and the highest-impact flows.
- [x] Test the Spring Shell commands: parameters, flows and presented results.
- [x] Create persistence and migration integration tests with a real test PostgreSQL or a compatible in-memory database; evaluate Testcontainers.
- [x] Create an isolated test configuration, without depending on credentials or local paths.
- [x] Establish useful coverage criteria and confirm the JaCoCo report in `verify`.

## Phase 3 — Configuration and security

- [x] Remove hardcoded credentials and cryptographic keys from `application.yml` and `scripts/reset-db.sh`; provide values through environment variables or local configuration ignored by Git.
- [x] Assess rotating the credentials/keys that may have been used outside disposable environments. Assessment in [`docs/security-rotation.md`](security-rotation.md): the AES keys and the database password are in the public history and must be rotated; since the data is disposable, rotation means changing the values in `.env` and running `./scripts/reset-db.sh`, without migrating data.
- [x] Review secrets storage: replace AES/CBC with a fixed IV by authenticated encryption and document a migration compatible with existing data. AES-256-GCM with random IV and `v2:` format; migration (clean cut) in [`docs/secrets-storage.md`](secrets-storage.md).
- [x] Ensure that secrets and sensitive data are not included in logs or error messages. Masked password prompt with no default; `CryptoHelper` no longer echoes values (covered in `CryptoHelperTest`); `SensitiveDataExposureTest` guards against `toString` leaking a password/key. Database/JDBC errors are left for Phase 5.
- [x] Externalize local storage and file paths, with clear validation at start-up. `CLI_STORAGE_PATH` and `CLI_FILES_PATH` in `.env`; `AdminPathsValidator` requires an absolute path, creates the storage if missing and fails start-up if any directory is missing or without permission.
- [x] Validate that paths resolved in `StorageService` stay inside the configured base directory. `getStoragePath` normalizes and requires `startsWith(base)`; otherwise it throws `ErrorCode.PATH_OUTSIDE_STORAGE` (save and delete). The check is lexical: it does not resolve symlinks inside the storage.
- [x] Review database and document directory permissions, plus the backup strategy. Postgres port only on `127.0.0.1`; `scripts/reset-db.sh` with dev mode (disposable) and `--persist` (volume); `scripts/backup.sh` (dump + tar, `600`); `AdminPathsValidator` requires storage `700` and files not writable by group/others. Superuser in the app kept as an accepted risk. See [`docs/backup-and-permissions.md`](backup-and-permissions.md).
- [x] Configure log levels per environment without disabling all the information needed for diagnostics. Root `WARN` and `com.onurbcd.cli` `INFO` (previously `root: off`); console only with `ERROR` and rotating file `logs/cli.log` (optional `CLI_LOG_PATH`); `dev` profile with `DEBUG` and SQL without bound values. Covered by `LoggingConfigurationTest`; see the Logging section of `README.md`.

## Phase 4 — Environment consistency and documentation

- [x] Translate all existing documentation to English: javadoc, comments, .md files, etc. Enum display labels (e.g. `"Saída"`) are domain data shown by the CLI and were intentionally kept in Portuguese.
- [x] Align database, user, container and credential names across `application.yml`, `README.md` and `scripts/reset-db.sh`. Canonical names: container `postgres-cli`, database `cli`, user/password from `CLI_DB_USERNAME` / `CLI_DB_PASSWORD`; the README Docker example (previously `postgres` / `eru-service`) now matches.
- [x] Document how to start a local PostgreSQL, configure variables and run the application in development and test environments. New "Running locally" section in `README.md` (development steps and test environment).
- [x] Review `scripts/reset-db.sh` to make the impact on data explicit and verify volume/persistence behavior. Impact summary and `[y/N]` confirmation (`--yes` to skip; refuses without a terminal), `docker rm -v` to avoid orphan anonymous volumes, `pg_isready` instead of `sleep 3`; verified against a throwaway container (see [`docs/backup-and-permissions.md`](backup-and-permissions.md)).
- [x] Update the project description and examples to reflect the real use of the CLI. README now opens with what the CLI manages (calendar, reference data, balances, budgets, bills, secrets) and a "Usage examples" section; `pom.xml` description updated.

## Phase 5 — Persistence, transactions and errors

- [x] Handle known database errors with useful domain messages, including constraint violations. `DatabaseErrorAspect` (around every `@Command`, new `spring-boot-starter-aspectj`) + `DatabaseErrorTranslator` + `DbConstraint` catalog of the 42 named constraints; messages depend on SQLSTATE, statement verb and FK side, with a generic fallback and no raw database text. `DbConstraintCatalogIT` keeps the catalog in sync with the migrations. No constraint renames were needed (all were already named).
- [x] Inject the required beans into constraint validators, where applicable. Already in place (`a5a0cec`): `MaxYearValidator(Clock)` and `MinYearValidator(AdminProperties)` use constructor injection via the Spring `LocalValidatorFactoryBean`, which `JpaConfig` also hands to Hibernate. New `JpaConfigValidationIT` proves it on the JPA persist path (valid, min year, below min, above current year); `JpaConfig` PIT 2/2. Note: Hibernate validates at flush, not at `persist`.
- [x] Ensure consistency between database transactions and multipart files: remove files if the transaction fails or write to the storage only after the commit. `StorageService` is transaction-aware: `saveFile` writes immediately but registers a `TransactionSynchronization` that removes the file unless the transaction commits; `deleteFile` is deferred to `afterCommit` (a failed deferred delete is only logged), so a rollback never loses a file whose row still exists. Outside a transaction both act immediately. Covered by `StorageServiceTest` (PIT 11/11).
- [x] Review limits and integrity constraints of the migrations and entities without changing already applied migrations; schema changes must use new Flyway migrations. `V12__harden_integrity_constraints.sql`: audit dates and `balance.payment_type` `NOT NULL`, `document.hash` `VARCHAR(32)`, 14 new CHECKs (positive amounts/values, levels/sequences, installment, size, calendar ranges, no self-parent category, one per enum column), `UNIQUE` on `bill.bill_document_id`/`receipt_id`/`balance_id` and 12 foreign-key indexes. Entities aligned (`mime_type` max 100, `nullable = false`); the 17 new constraints are in the `DbConstraint` catalog. `HardenedIntegrityMigrationIT` covers them (enum CHECKs are compared with the Java enums). Not duplicated in the database: string minimum lengths, `ref_year` bounds (configurable) and the vestigial always-null `balance.name`/`bill.name` columns.

## Phase 6 — Features and refactorings

- [x] Create a tree view for categories. `category-tree` command (`--name` for a category and all its descendants, `--active` to filter by status; inactive nodes are marked): `CategoryRepository.getTreeNodes` projection → `CategoryService.getTree` builds the hierarchy → `ShellHelper.printTree` draws it. Covered by unit tests, `CategoryRepositoryIT` and PIT (100%).
- [x] Show a seconds counter during CLI start-up, until the shell is ready. `StartupCounter` (daemon thread) starts in `main` and is stopped on `ApplicationStartedEvent`; covered by `StartupCounterTest` (100% lines, PIT 12/12) and protected in the JaCoCo gate. Added out of order at the user's request; the active phase remains 4.
- [x] Complete the `version` command with useful application version information. No new code: the built-in Spring Shell `version` command is fed by the `build-info` goal of `spring-boot-maven-plugin` and by `git-commit-id-maven-plugin` (BOM-managed, tolerates builds without `.git`), and `spring.shell.command.version.show-*` in `application.yml` shows name, version, Git branch, short commit and commit time (build time omitted: the reproducible build pins it to 1980). Guarded by `VersionCommandConfigurationTest`.
- [x] Evaluate organizing code by feature/domain as the project grows, without a broad reorganization lacking proven benefit. Evaluation only, no code change: ~10 domains with 4–6 main classes each, low one-way coupling between services (`Balance`/`Bill`/`Budget` use `Sequence`, `Day`, `Document`, `Source`, `BillType`; `Category`/`Source`/`Secret` use none), `dto/` and `param/` already grouped by feature. A move would touch tests, JaCoCo/PIT gates, the `DbConstraint` catalog and component scanning for no behavior gain, so the layered structure is kept. Revisit if the project grows past ~15 domains or cross-domain coupling starts to form cycles.

## Phase 7 — Continuous quality

- [x] Set up a quality workflow/pipeline (`.github/workflows/quality-gate.yml`) pointed at SonarCloud (`onurbcd_cli`); the SonarQube instance on the old machine was dropped in favor of SonarCloud.
- [x] Define automated checks for compilation, tests, coverage and static analysis. No new code: `./mvnw verify -Plint` (workflow and `scripts/validate.sh`) runs Error Prone at compile time, unit tests (`*Test`) and Testcontainers ITs (`*IT`), the JaCoCo report and the 100% line/branch per-class gate (`jacoco-check`), the Spotless import check, and Checkstyle, PMD and SpotBugs (report-only, enforced with `-Dlint.fail=true` in the "Enforce lint" step); the workflow also checks that `jacoco.xml` exists and waits for the SonarCloud quality gate.
- [x] Document local execution and pipeline configuration. README: "Validate before pushing" (`scripts/validate.sh` modes) and a new "Pipeline (GitHub Actions + SonarCloud)" section (triggers, steps and failure conditions, `SONAR_TOKEN`, SonarCloud project, branch protection, running Sonar locally). Documentation only.

## Initial snapshot of the project

- Maven module CLI application, with Java 21 in the initial state, Spring Boot 3.5.11 and Spring Shell 3.4.1.
- 227 Java files under `src/main/java/com/onurbcd/cli`, organized mainly by responsibility: `command`, `service`, `persistency`, `dto`, `param`, `mapper`, `validator`, `config`, `factory`, `helper`, `formatter` and `util`.
- PostgreSQL with Spring Data JPA/Hibernate; Flyway with 11 migrations; QueryDSL for predicates; MapStruct and Lombok for mapping and boilerplate.
- Other dependencies and tools include Jakarta Validation, Jackson, Apache Commons Lang, SpotBugs annotations, Maven Wrapper, JaCoCo and Sonar configuration.
- There were no Java test classes in `src/test`; there was only an empty `src/test/resources/application.properties`.
- The existing layered architecture is a suitable base: commands should delegate rules to services, services coordinate transactions and repositories encapsulate access/queries. A domain-based organization can be evaluated incrementally.
- Runtime configuration in `src/main/resources/application.yml`; future migrations must follow `V<number>__description.sql` and not rewrite applied migrations.
- `.editorconfig` establishes UTF-8, LF, four spaces in Java and two in XML/YAML.

## Reference commands

- `./mvnw clean package` — compile and package.
- `./mvnw test` — run tests.
- `./mvnw spring-boot:run` — start the CLI.
- `./mvnw verify` — validate the build and generate the JaCoCo report.

## Notes for resuming

- The file found in the repository was named `todo-list`, not `todo.txt`; its content was incorporated into this plan and the original was kept.
- `CLAUDE.md` must point to this file. Update that reference if the plan is renamed.
- When completing a task, tick the corresponding checkbox and update the active phase. Do not tick items as done merely by intention or by running without verification.
