# Eru Service

A personal-finance command-line application: an interactive shell (Spring Shell) backed by PostgreSQL for managing monthly budgets, balances (income and expenses), bills, documents and secrets. It is a single-user tool that runs locally; there is no server or web interface.

What it manages:

| Area | Commands | Purpose |
|------|----------|---------|
| Calendar | `day-create`, `day-get` | Create the days of a month and list the available years and months. Everything else is dated against these days. |
| Reference data | `category-*`, `source-*`, `income-source-*`, `bill-type-*` | Categories, money sources (accounts), income sources and bill types used to classify entries. |
| Balances | `balance-*` | Income and outcome entries per day, with filters, sums, status and ordering (`balance-swap-position`). Documents can be attached. |
| Budgets | `budget-*` | Monthly budget items per bill type; copy a month to another and sum by month. |
| Bills | `bill-open`, `bill-close`, `bill-save`, `bill-get` | Open a month's bills from the budget, register payment and receipt documents, and close the month. |
| Secrets | `secret-*` | Store passwords encrypted with AES-256-GCM; `secret-copy` puts a password on the clipboard without printing it. |

Most areas follow the same pattern: `<area>-save`, `-get`, `-get-all`, `-update` (active status) and `-delete`; run `help` inside the shell for the full list and `help <command>` for its options.

## Usage examples

Start the application (see [Running locally](#running-locally)) and type commands at the prompt. Options have a long form (`--year`) and a short form (`-y`). Commands that create or edit data without all their options (such as `*-save`) ask for the missing values interactively.

```text
help                                   # list every command
help balance-get-all                   # options of one command

day-create --calendarYear 2026 --calendarMonth 5     # create the days of May 2026
day-get                                              # list years and months

category-save                          # create a category (interactive prompts)
category-get-all --search food         # list categories matching "food"
category-tree --name Food              # show "Food" and all its descendants as a tree

balance-save                           # create an income or outcome (interactive prompts)
balance-get-all --year 2026 --month 5 --balanceType OUTCOME
balance-sum --year 2026 --month 5      # totals for the month

budget-copy --fromYear 2026 --fromMonth 4 --toYear 2026 --toMonth 5
budget-sum-month --refYear 2026 --refMonth 5

bill-open --year 2026 --month 5        # open the month's bills from the budget
bill-close --year 2026 --month 5       # close them once paid

secret-save                            # store a secret (masked password prompt)
secret-copy --id <uuid>                # copy its password to the clipboard
```

Ids are UUIDs, printed by the `*-save` and `*-get-all` commands. `*-get-all` is paginated (`--pageNumber`, `--pageSize`, `--direction`, `--properties`).

## Prerequisites

- Java 25 (the repository includes `.sdkmanrc` for SDKMAN; enable `sdkman_auto_env=true` to activate it automatically when entering the project directory).
- The Maven Wrapper is included. Use `./mvnw` to use the Maven version configured for this project.
- A local PostgreSQL instance to run the application.

Activate the project Java version and check the environment:

```bash
sdk env
java -version
./mvnw --version
```

## Development

```bash
./mvnw clean package       # compile and package
./mvnw test                # run tests
./mvnw verify              # verify the build and generate the JaCoCo report
./mvnw spring-boot:run     # start the CLI (requires PostgreSQL)
```

### Validate before pushing

`./scripts/validate.sh` runs locally what the GitHub Actions workflow runs, except Sonar (which runs on push). If it passes, the workflow's build and lint steps should pass too.

```bash
./scripts/validate.sh              # same steps as the workflow, from a clean build
./scripts/validate.sh --quick      # one strict pass, stops at the first failing tool; faster for iterating
./scripts/validate.sh --no-clean   # reuse the existing target/ directory
```

The default mode mirrors the workflow: `verify -Plint` in report-only mode first (Error Prone, unit tests, JaCoCo report and gate, Spotless check, then Checkstyle, PMD and SpotBugs, so every tool runs and every report exists), a check that the JaCoCo report exists, and finally the enforcement run that fails on any Checkstyle, PMD or SpotBugs finding. It prints a summary (tests, line coverage, and the number of findings per tool) and exits non-zero on the first failing step, so it can also be used from a git hook. It needs JDK 25 (`sdk env`). `--quick` runs `verify -Plint -Dlint.fail=true` once; it is faster but shows only the first failing linter, so use the default mode before pushing. A full run took about a minute on the author's machine.

### Import hygiene (Spotless)

The build checks the imports of every Java file under `src` with the Spotless Maven plugin: no unused imports, and a fixed order (all other imports, then `javax`, then `java`, then `static`, each group separated by a blank line; this is IntelliJ's default order). Only imports are checked; code formatting is not.

`./mvnw verify` runs `spotless:check` and fails the build when a file does not follow the rule. To check or fix on demand:

```bash
./mvnw spotless:check      # report files that violate the rule, without changing them
./mvnw spotless:apply      # fix imports in place
```

If you use IntelliJ, enabling "Reformat code" and "Optimize imports" under Settings > Tools > Actions on Save keeps files compliant, as long as the IDE's import order is the default one (Settings > Editor > Code Style > Java > Imports).

### Static analysis

Two layers, with different costs:

**Error Prone (always on).** It runs inside `javac`, so every `compile`, `test` and `verify` reports likely bugs as compiler warnings (`[WARNING] ... [EqualsGetClass] ...`). Generated code (Lombok, MapStruct, QueryDSL) is not reported. Findings are warnings; only Error Prone's error-level checks fail the compilation. The code base currently compiles with no warnings, so any new one is worth looking at.

Error Prone needs the `--add-exports`/`--add-opens` flags for `jdk.compiler` on JDK 17 and later. They live in `.mvn/jvm.config`, which `./mvnw` and IntelliJ's Maven import read automatically. If you run a plain `mvn` from another place, make sure that file is honored, or the compilation fails with `IllegalAccessError`.

**Checkstyle, PMD and SpotBugs (opt-in `lint` profile).** They slow `verify` down, so they only run when asked:

```bash
./mvnw verify -Plint                   # report only: prints findings, never fails the build
./mvnw verify -Plint -Dlint.fail=true  # fail the build on any finding
```

| Tool | Looks for | Configuration | Report |
|---|---|---|---|
| Checkstyle | Naming and convention slips (inner assignments, missing braces, long methods). Layout and imports are not checked. | `config/checkstyle/checkstyle.xml` | `target/checkstyle-result.xml` |
| PMD | Bug-prone code and best-practice violations (unused parameters, default charset, overridable calls in constructors). | `config/pmd/ruleset.xml` | `target/pmd.xml` |
| SpotBugs | Probable bugs in the bytecode (null dereferences, unnecessary boxing). Threshold: medium. | `config/spotbugs/exclude.xml` | `target/spotbugsXml.xml` |

Checkstyle and PMD analyze only hand-written code under `src/main/java`; tests and generated sources (QueryDSL `Q*`, MapStruct implementations) are skipped. SpotBugs works on the compiled classes and excludes the generated ones through its filter file.

Each configuration file lists what was excluded and why (for example `EI_EXPOSE_REP` in SpotBugs, caused by Lombok getters and Spring constructor injection). To silence a rule, change it in the file above with a comment explaining the reason; avoid `@SuppressWarnings` on individual classes. The profile is report-only by default so it can be adopted gradually: fix the findings, then enable `-Dlint.fail=true` (or set `lint.fail` to `true` in `pom.xml`) so new findings break the build.

### Pipeline (GitHub Actions + SonarCloud)

`.github/workflows/quality-gate.yml` (workflow "Quality Gate") runs on every push to `main` and on pull requests (opened, synchronized, reopened). A new push to the same branch or PR cancels the previous run. The single job runs on `ubuntu-latest` (30 minute timeout, JDK 25 Temurin, Maven and Sonar caches) with these steps, in order:

| Step | Command / action | Fails when |
|---|---|---|
| Build, test and analyze | `./mvnw verify -Plint` (report-only lint) | compilation, a test or IT (Testcontainers uses the runner's Docker), the JaCoCo 100% per-class gate, or the Spotless import check fails |
| Check coverage report | `test -s target/site/jacoco/jacoco.xml` | the report is missing (Sonar would silently import no coverage) |
| Run SonarQube Analysis | `sonar-maven-plugin:sonar -Dsonar.projectKey=onurbcd_cli -Dsonar.qualitygate.wait=true` | the SonarCloud quality gate fails |
| Enforce lint | `./mvnw verify -Plint -Dlint.fail=true -DskipTests` | Checkstyle, PMD or SpotBugs report any finding (runs even if the quality gate failed, but not if Sonar was skipped) |
| Upload reports | artifact `quality-reports` (14 days) | never; contains surefire reports, JaCoCo, `checkstyle-result.xml`, `pmd.xml`, `spotbugsXml.xml` |

Configuration needed outside the repository:

- Repository secret `SONAR_TOKEN`: a SonarCloud token with analysis permission on the project. `GITHUB_TOKEN` is provided by GitHub and lets Sonar read PR information.
- SonarCloud: organization `onurbcd` and project key `onurbcd_cli` (also set in `pom.xml` as `sonar.organization`, `sonar.host.url` and `sonar.coverage.exclusions`). Analysis needs the full Git history, so the checkout uses `fetch-depth: 0`.
- To make the check mandatory, require the "Build, analyze and quality gate" job in the branch protection rules of `main`.

Locally, `./scripts/validate.sh` reproduces every step except Sonar (see "Validate before pushing"). To run Sonar from your machine, export `SONAR_TOKEN` and run the same `sonar-maven-plugin` command after `./mvnw verify -Plint`.

## Automated Tests

Automated tests check that the application's rules and integrations behave as expected. Unit tests exercise a class or small unit in isolation, making failures easier to locate and keeping feedback fast. Integration tests check boundaries such as persistence, database queries, and Flyway migrations against PostgreSQL.

Tests live under `src/test/java`, mirror the production package structure, and use the `*Test` suffix. JUnit Jupiter provides the test framework, Mockito isolates collaborators, and AssertJ provides readable assertions. Test objects are built with `TestFactory` helpers that return valid, fixed values; set the values that matter to a scenario explicitly so the test's intent stays clear.

Unit tests (`*Test`) run with `./mvnw test`. Integration tests (`*IT`) run in the `verify` phase (Failsafe), so use `./mvnw verify` to run everything:

```bash
./mvnw test      # unit tests only (fast)
./mvnw verify    # unit + integration tests, JaCoCo report and coverage check
```

PostgreSQL integration tests use Testcontainers and start a disposable PostgreSQL container. A Docker-compatible container runtime must be available. The database connection comes from the container (`@ServiceConnection`) and any other property a test needs is set in the test itself (`@DynamicPropertySource` or `@TestPropertySource`); `src/test/resources/application.properties` is empty. Tests therefore do not require the runtime database credentials or local storage paths.

To run an individual test class, use its class name:

```bash
./mvnw -Dtest=NumberUtilTest test
```

### Coverage report and gate

`./mvnw verify` writes the JaCoCo report: HTML at `target/site/jacoco/index.html` (open it and click through packages to see which lines and branches are not covered) and XML at `target/site/jacoco/jacoco.xml` (used by Sonar). Unit and integration coverage go into the same report.

The goal is 100% line and branch coverage of handwritten production code, reached one class at a time. To avoid breaking the build for classes that have no tests yet, the build only enforces 100% on the classes matched by the `jacoco.check.includes` property in `pom.xml`. Its default matches nothing. To check a single class:

```bash
./mvnw verify -Djacoco.check.includes=com/onurbcd/cli/util/NumberUtil.class
```

The value is one class-file pattern: slashes, `.class` suffix, wildcards allowed. If the class is below 100% the build fails and prints which rule was violated. Once a class reaches 100%, add its pattern as an `<include>` in the `jacoco-check` execution of `pom.xml` so it stays protected, and then tick it off in `docs/roadmap.md`. When a whole package is done, one pattern for the package is enough (for example `com/onurbcd/cli/dto/**/*.class`); from then on, any new class in it must be tested too or the build fails. Generated code (mapper implementations, QueryDSL `Q*` classes) and the application bootstrap are not part of the target.

### Mutation testing (PIT)

100% coverage proves the code ran, not that the tests would notice a bug. PIT changes the code in small ways (flips a condition, removes a call) and checks that some test fails; a change that no test notices is a "surviving mutant" and means an assertion is missing. It is slow, so it is not part of the normal build. Run it on one class:

```bash
./mvnw test-compile org.pitest:pitest-maven:mutationCoverage \
  -Dpit.target.classes=com.onurbcd.cli.util.NumberUtil \
  -Dpit.target.tests='com.onurbcd.cli.util.NumberUtilTest*'
```

`test-compile` is part of the command on purpose: the PIT goal does not compile, so without it PIT mutates against stale `target/test-classes` and reports survivors that no longer exist. The report is written to `target/pit-reports/index.html`. The build fails if fewer than 90% of mutants are killed (`pit.mutation.threshold`).

### Writing tests with the Claude Code skill

The `java-testing` skill (a general Claude Code skill, not part of this repository) writes the tests for **one class or one whole package per run**. In Claude Code, run:

```
/java-testing NumberUtil
/java-testing com.onurbcd.cli.config
```

A package argument covers the classes directly in that package (add `.**` to include sub-packages, e.g. `com.onurbcd.cli.service.**`). The skill lists the classes, skips what is not testable or already gated, asks for confirmation when there are more than about 8, and then runs the full workflow (tests, JaCoCo, PIT, gate) class by class. Use it for packages with few classes or when you want to do more in one go.

The skill finds the class, reads `pom.xml` to match the project's versions, lists every branch, exception and collaborator call, writes `NumberUtilTest` (and an `*IT` when a real database is needed), measures coverage with JaCoCo until the class reaches 100%, runs PIT (always, never skipped), and reports what it did. The skill is not allowed to skip any of its steps. It never runs write git commands, so review and commit the result yourself. A typical session for one class:

1. `/java-testing <ClassName>`
2. `./mvnw verify -Djacoco.check.includes=<package/path>/<ClassName>.class` to confirm 100%
3. Run the PIT command above and fix any surviving mutant
4. Add the class (or, for a finished package, the package pattern) to the permanent gate in `pom.xml` and update `docs/roadmap.md`

Test conventions used by the skill: method names as `given<Input>_when<Condition>_should<Result>`, a `@Nested` class per method under test, English `@DisplayName`, AssertJ assertions only, `verifyNoMoreInteractions` on every mock, and no dependence between tests.

## Credentials and keys (`.env`)

Credentials and encryption keys are not stored in `application.yml`. Copy `.env.example` to `.env` (ignored by Git), fill in the values and run the application from the repository root: `application.yml` imports `./.env` and the same names can alternatively be provided as OS environment variables. The application fails to start with a clear message if any of them is missing or if a configured path is relative or inaccessible. `scripts/reset-db.sh` reads `CLI_DB_USERNAME` and `CLI_DB_PASSWORD` from the same source.

| Variable | Purpose |
|----------|---------|
| `CLI_DB_USERNAME` / `CLI_DB_PASSWORD` | PostgreSQL credentials |
| `CLI_STORAGE_PATH` | Absolute path of the document storage directory; created with `700` if missing, must be readable and writable and not accessible by group/others |
| `CLI_FILES_PATH` | Absolute path of the directory listed when attaching files; must exist and be readable |
| `CLI_CRYPTO_KEY` | AES-256-GCM key: Base64 of 32 random bytes (`openssl rand -base64 32`) used to encrypt secrets |

The previous values were committed to this public repository, so they must be rotated; see [`docs/security-rotation.md`](docs/security-rotation.md). The secrets storage format and its migration are described in [`docs/secrets-storage.md`](docs/secrets-storage.md) (both in Portuguese).

## Logging

Logs go to a rotating file (`./logs/cli.log`, or `$CLI_LOG_PATH/cli.log`; 10 MB per file, 14 days, 100 MB cap) because the interactive shell shares the console. Default levels: root `WARN`, `com.onurbcd.cli` `INFO`; the console only shows `ERROR`. Run with `SPRING_PROFILES_ACTIVE=dev` for `DEBUG` application logs and SQL statements (without bound values; never set `org.hibernate.orm.jdbc.bind` to `TRACE`, it would write secrets to the log).

## Database error messages

When the database rejects a write, the command fails with a domain message instead of the raw PostgreSQL text (which carries the rejected values), e.g. `Could not delete the day: it is still used as the payment date of bill records`. `DatabaseErrorAspect` wraps every `@Command` method and `DatabaseErrorTranslator` builds the message from the SQLSTATE, the statement (create/update/delete), which side of a foreign key was written and the `DbConstraint` catalog; anything it cannot classify gets a generic message. **Every new migration that adds or renames a constraint must add or update its `DbConstraint` entry**: `DbConstraintCatalogIT` compares the catalog with the migrated schema and fails otherwise.

## Database modes, permissions and backup

`./scripts/reset-db.sh` recreates the local PostgreSQL container bound to `127.0.0.1`. Without flags it is disposable (no named volume; the container and its data are removed on every run); `--persist` keeps data in a named volume and `--persist --wipe` also deletes it. The script prints the impact and asks for confirmation before destroying data; pass `--yes` to skip the prompt. `./scripts/backup.sh` dumps the database and archives the documents. The storage directory must be private to the owner (`chmod 700`), otherwise the application refuses to start. Details (in Portuguese): [`docs/backup-and-permissions.md`](docs/backup-and-permissions.md).

## Running locally

### Development environment

1. **Configure the variables.** Copy the template and fill it in (see [Credentials and keys](#credentials-and-keys-env) for each variable):

   ```bash
   cp .env.example .env
   openssl rand -base64 32          # paste the output into CLI_CRYPTO_KEY
   ```

   Use absolute paths for `CLI_STORAGE_PATH` and `CLI_FILES_PATH`; `CLI_FILES_PATH` must already exist. `.env` is read from the directory where you start the application, so run from the repository root. Variables set in the OS environment are an alternative to `.env`.

2. **Start PostgreSQL.** Docker is required. The script reads `CLI_DB_USERNAME` and `CLI_DB_PASSWORD` from `.env` and creates the container `postgres-cli` (PostgreSQL 17, database `cli`, bound to `127.0.0.1:5432`):

   ```bash
   ./scripts/reset-db.sh              # disposable: no volume, data is lost on every run
   ./scripts/reset-db.sh --persist    # keeps data in the volume postgres-cli-data
   ```

   The application connects to `jdbc:postgresql://localhost:5432/cli` and Flyway applies the migrations on start-up, so no manual schema setup is needed.

3. **Run the application.**

   ```bash
   ./mvnw spring-boot:run
   SPRING_PROFILES_ACTIVE=dev ./mvnw spring-boot:run   # DEBUG logs and SQL statements
   ```

   The interactive shell opens once start-up finishes. If a variable is missing or a path is invalid, the application stops with a message naming the problem. Logs are written to `logs/cli.log`, not to the console.

### Test environment

Tests do not use `.env`, the development database or local paths. `./mvnw test` runs the unit tests and needs neither PostgreSQL nor Docker. `./mvnw verify` also runs the `*IT` integration tests, which start their own disposable PostgreSQL through Testcontainers, so only a Docker-compatible runtime is needed. Do not start `postgres-cli` for tests, and expect no test to touch its data. See [Automated Tests](#automated-tests).

## Postgres in Docker

Prefer `./scripts/reset-db.sh`. The manual equivalent below uses the same names as the script, `application.yml` and `scripts/backup.sh`: container `postgres-cli`, database `cli`, user and password from `CLI_DB_USERNAME` / `CLI_DB_PASSWORD`.

```bash
docker run --name postgres-cli -d \
  -p 127.0.0.1:5432:5432 \
  -e POSTGRES_USER="$CLI_DB_USERNAME" \
  -e POSTGRES_PASSWORD="$CLI_DB_PASSWORD" \
  -e POSTGRES_DB=cli \
  postgres:17
```

## Update Maven Wrapper Version

```bash
# verify current version
$ ./mvnw --version

# update to latest version
$ ./mvnw -N wrapper:wrapper -Dmaven=3.10.1

# confirm update
$ ./mvnw --version
```
