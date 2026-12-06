# CLAUDE.md

Guide for working in this repository. It is meant to be enough to implement a new feature without reading the whole project. For user-facing docs (setup, env vars, command list, lint, coverage, backup) see [`README.md`](README.md); for the plan see [`docs/roadmap.md`](docs/roadmap.md).

## 1. Overview

**Eru Service**: a single-user, local personal-finance CLI (Spring Shell, interactive) backed by PostgreSQL. No web layer (`web-application-type: NONE`).

- Java 25, Spring Boot 4.0.9, Spring Shell 4.0.3 (`org.springframework.shell.core.command.annotation.*`).
- Spring Data JPA/Hibernate + QueryDSL (`Q*` classes are generated), MapStruct, Lombok, Flyway, Jackson 3 (`tools.jackson`), jspecify (`@NullMarked` on the root package, `@Nullable` for nullable values).
- Base package `com.onurbcd.cli`, flat layered structure by responsibility (revisit only if the project grows past ~15 domains).

Docs map:

| File | Content |
| --- | --- |
| `README.md` | setup, `.env`, commands per area, Docker DB, logging, Spotless, Error Prone/Checkstyle/PMD/SpotBugs, tests, JaCoCo gate, PIT, `/java-testing` |
| `docs/roadmap.md` | phased plan and checkboxes (active phase is stated at the top) |
| `docs/backup-and-permissions.md` | DB modes, file permissions, backup/restore |
| `docs/secrets-storage.md` | secret encryption format (`v2:` AES-256-GCM) |
| `docs/security-rotation.md` | credential rotation decision/procedure |
| `docs/java25-spring-boot4-upgrade.md` | historical upgrade runbook |

## 2. Working rules

- **Git:** never run write/state-changing git operations (commit, push, pull, branch, merge, rebase, reset, checkout). Leave changes in the working tree. Read-only git is fine. Commit messages are Conventional Commits, often scoped: `feat(bill): ...`, `refactor(package): ...`, `build(maven): ...`, `docs(roadmap): ...`; concise imperative summary.
- **Build tool:** always `./mvnw`, never a system `mvn`. JDK 25 (`.sdkmanrc`, `sdk env`).
- **Before handing work back:** run `./scripts/validate.sh` (it runs everything CI runs except Sonar; `--quick` for one pass, `--no-clean` to skip clean). For tiny changes `./mvnw test` is the minimum.
- **Tests:** whenever you generate or change tests, invoke the `java-testing` skill (Skill tool) instead of writing them ad hoc.
- **Database:** schema changes go in a new Flyway migration; never edit one that may already be applied. Do not commit credentials, `.env`, or `.claude/settings.local.json`.
- **Final report:** say what was verified and what was not (e.g. startup against a real database, Docker ITs).
- Do not add boilerplate that Lombok/MapStruct already provide; do not introduce alternative patterns where one exists (see sections 6 to 9).

## 3. Roadmap workflow

When the user says "roadmap", "TODO", "next item", "pick up the TODO":

1. Read all these steps and execute every one of them.
2. Take the first unchecked item of the active phase, one item at a time; never start the next on your own.
3. Analyze the current code, present a short plan, ask only about decisions that belong to the user, then execute.
4. For any test work use the `java-testing` skill.
5. Verify (`./scripts/validate.sh`, or at least `./mvnw test` for small changes) and tick `[x]` in `docs/roadmap.md` only after it passes.
6. When a phase has no unchecked items, update "Active phase" in `docs/roadmap.md`.
7. No write git operations.
8. Finish by stating what was and was not verified.
9. Generate the Conventional Commit message for the work and present it for the user to commit.

Keep `docs/roadmap.md` pointing at this file; update it if the plan is renamed.

## 4. Commands

```
./mvnw clean package                  # compile + package
./mvnw test                           # unit tests (*Test); no Docker/PostgreSQL needed
./mvnw verify                         # + *IT (Testcontainers, needs Docker), Spotless import check, JaCoCo report + gate
./mvnw verify -Plint                  # + Checkstyle, PMD, SpotBugs (report only); add -Dlint.fail=true to fail
./mvnw -Dtest=NumberUtilTest test     # single test class
./mvnw spotless:apply                 # fix import order / unused imports
./mvnw spring-boot:run                # start the CLI (needs .env + PostgreSQL)
./scripts/validate.sh [--quick|--no-clean]
./scripts/reset-db.sh [--persist [--wipe]] [--yes]   # container postgres-cli (PostgreSQL 17, 127.0.0.1:5432, db cli)
./scripts/backup.sh [dest]            # pg_dump + tar of the storage dir
```

- `validate.sh` default: `verify -Plint` (report) -> check `target/site/jacoco/jacoco.xml` -> `verify -Plint -Dlint.fail=true -DskipTests`; prints tests, line coverage, Error Prone warnings and Checkstyle/PMD/SpotBugs counts. `--quick` = one `verify -Plint -Dlint.fail=true`.
- CI (`.github/workflows/quality-gate.yml`): `verify -Plint`, Sonar (SonarCloud, waits for the quality gate), then an "enforce lint" step; uploads `quality-reports`.
- Error Prone always runs at compile time (warnings; only error-level checks fail). It needs `.mvn/jvm.config` (`--add-exports/--add-opens jdk.compiler/...`); without it the build fails with `IllegalAccessError`.
- PIT (on demand, threshold 90): `./mvnw test-compile org.pitest:pitest-maven:mutationCoverage -Dpit.target.classes=<fqcn> -Dpit.target.tests='<fqcn>Test*'`.
- Run one class against the coverage gate: `./mvnw verify -Djacoco.check.includes=com/onurbcd/cli/util/NumberUtil.class`.

## 5. Configuration

- `application.yml` imports `optional:file:./.env[.properties]` (run from the repo root; OS env vars also work). Keys (see `.env.example`): `CLI_DB_USERNAME`, `CLI_DB_PASSWORD`, `CLI_CRYPTO_KEY` (Base64 of 32 bytes), `CLI_STORAGE_PATH` (absolute, `700`), `CLI_FILES_PATH` (absolute, readable dir), optional `CLI_LOG_PATH`.
- `admin.*` binds to `config/property/AdminProperties` (`crypto.key`, `minYear` = 2013, `storagePath`, `filesPath`). `AdminPathsValidator` (an `InitializingBean`) fails startup with a clear message on a missing/invalid path or loose permissions.
- Datasource `jdbc:postgresql://localhost:5432/cli`; Flyway `classpath:db/migration`, schema `public`; JPA `ddl-auto: validate` (entities and migrations must agree), JDBC time zone UTC.
- Logging: file `logs/cli.log` (10MB, 14 days, 100MB cap), root `WARN`, `com.onurbcd.cli` `INFO`, console only `ERROR`. Profile `dev` (`SPRING_PROFILES_ACTIVE=dev`) = DEBUG + SQL. **Never** set `org.hibernate.orm.jdbc.bind` to `TRACE` (logs secrets).
- Tests do not use `.env`, the dev DB or local paths. `src/test/resources/application.properties` is empty; ITs get the DB from Testcontainers (`@ServiceConnection`) and set properties with `@DynamicPropertySource`/`@TestPropertySource`. Do not start `postgres-cli` for tests.
- Beans in `config/`: `ClockConfig` (system clock), `RandomConfig` (`SecureRandom`), `EruConfig` (`eruMapper` Jackson 3 `JsonMapper`, `LocalDateTimeFormatter`, `BigDecimalFormatter` pt-BR currency), `JpaConfig` (`@EnableJpaAuditing`, Hibernate uses the Spring `Validator` so constraint validators get constructor injection), `PromptConfig` (`eru-shell:> ` prompt).
- `CliApp`: `@SpringBootApplication`, `@EnableJpaRepositories(persistency.repository)`, `@EntityScan(persistency.entity)` (Boot 4 package `org.springframework.boot.persistence.autoconfigure`), forces UTC, package-private `main`. Excluded from JaCoCo/Sonar coverage. `StartupCounter` prints the "Starting CLI... Ns" ticker.
- Lombok config lives in `src/main/java/lombok.config` (adds `@Generated`, so Lombok code is excluded from JaCoCo).

## 6. Architecture

`src/main/java/com/onurbcd/cli`:

| Package | Responsibility |
| --- | --- |
| `command` | Spring Shell commands (`BaseCommand` + one `XCommand` per area) |
| `service` | business logic (`CrudService`, `AbstractCrudService`, sequence services, `StorageService`) |
| `persistency/entity` | JPA entities (`Audit` -> `Prime` -> entity) and `Entityable`, `SequenceEntity` |
| `persistency/repository` (+`impl`) | Spring Data repos, QueryDSL projections (`CustomRepository`) |
| `persistency/predicate` | QueryDSL predicate builders for filters |
| `dto` (+ per-feature subpackages, `filter`) | read DTOs, save DTOs, patch DTOs, filters |
| `mapper` | MapStruct mappers |
| `param` (+`flow`) | command/flow parameter objects |
| `factory` | exhaustive `switch` factories keyed by `FlowType` |
| `validator` | business-rule validators and `Action` guard |
| `enums` | domain enums, `ErrorCode`, `FlowField`, `EruTable`, `DbConstraint`, `Domain`, `FlowType`, `QueryType` |
| `exception` | `ApiException`, `DatabaseErrorTranslator` |
| `aspect` | `DatabaseErrorAspect` |
| `helper` | `ShellHelper` (output), `CryptoHelper`, `ClipboardHelper` (`@Helper` beans) |
| `formatter` | Spring Shell formatters (`LocalDateTime`, `BigDecimal`, `Codeable`) |
| `util` | `Constant` and static utilities |
| `annotation` | `@Helper`, `@PrimeService`, `@Validator`, `@MinYear`, `@MaxYear` |
| `config` | beans and `@ConfigurationProperties` |

Keep command / service / repository / mapper responsibilities in their own packages.

## 7. Patterns in detail

### 7.1 Commands (`command/**`)

- `@Component @CommandGroup(name = <Constant>)`, extends `BaseCommand`, constructor passes `super(service, flowBuilder, shellHelper, Constant.X, EruTable.X, validator)`.
- Standard commands per entity: `x-save` (optional `--id`), `x-delete`, `x-get`, `x-get-all`, `x-update` (toggles `active`). `get-all` options: `-n pageNumber` (default 1, `@Min(1)`), `-s pageSize` (10), `-d direction` (ASC), `-a active`, `-f search`, entity filters, `-p properties` (varargs; resolved with `ParamUtil.getSortProps(properties, defaults...)`). `get-all` has `@SuppressWarnings("java:S107")` since each argument is a public shell option.
- Commands delegate to `baseSave`, `baseDelete`, `baseGet`, `baseGetAll`, `baseUpdate`; they never print directly, they **return** a string built with `ShellHelper.success/warning/error`.
- `preSaveFlow(CommandParam)` loads `SelectItem`s from services and returns `SaveFlowParam.<factory>(...)` or `SaveFlowParam.noArgs(FlowType.X)`. If a prerequisite entity is mandatory: `Action.checkIfNotEmpty(items).orElseThrow(ErrorCode.X_REQUIRED)`. Multi-flow commands (Bill) `switch` on `params.getFlowType()` with `yield` and throw `IllegalStateException` on `default`.
- Option validation: `@NotNull`, `@Min`, `@Max`, `@MinYear`/`@MaxYear` on year options.
- `ShellHelper`: `printJson` (single get), `printTable(Page, EruTable)` / `printTable(Iterable, EruTable)`, `printTree`, ANSI wrappers. `EruTable` headers are `KEY -> VALUE` maps; keys must match read-DTO bean properties.
- `DatabaseErrorAspect` wraps every `@Command` method (see 7.5).

### 7.2 Save flow, end to end

1. `XCommand.save(id)` -> `baseSave(CommandParam.of(id))`.
2. If `id != null`, load the existing DTO (`crudService.getById`).
3. `preSaveFlow` -> `SaveFlowParam`; `SaveFlowParamFactory.create(dto, preParams)` -> `XSaveFlowParam.of(dto, params)` (prefilled defaults via `ParamUtil`).
4. `FlowFactory.create(flowBuilder, paramable)` -> `FlowSupplier` (`createXSaveFlow` uses `FlowBuilderWrapper`: `input`, `secretInput`, `select`, `multiSelect`, `confirm`, `execute`; fields are `FlowField(id, label)` built from `Constant.X_ID`/`X_LABEL`).
5. `FlowUtil.runFlowSafely(flow)`; `null` means Ctrl+C -> `shellHelper.warning(OPERATION_CANCELLED)`.
6. `SaveDtoFactory.create(context, dto, type)` -> `XSaveDto.of(context, existing)` (values read with `FlowUtil.getString(context, X_ID)`, `normalizeSpace`, `toUUID`).
7. `ValidatorUtil.validate(validator, saveDto)` (Bean Validation); violations are returned as `shellHelper.error(...)`.
8. `crudService.save(saveDto, id)` -> returns the id; command replies `success(SAVE_SUCCESS.formatted(name, id))`.

`SaveFlowParamFactory`, `FlowFactory` and `SaveDtoFactory` are **exhaustive `switch` expressions over `FlowType` with no `default`**; adding a `FlowType` value breaks compilation until all three have a case. The `ComponentFlow` is Spring Shell's (`org.springframework.shell.jline.tui.component.flow`), there is no external flow library.

### 7.3 Services (`service/**`)

- `CrudService`: `save`, `validate`, `fillValues`, `delete` (`@Transactional`), `getById`, `getAll`, `update` (`@Transactional`), `getItems`.
- `AbstractCrudService<E, D, P extends BasePredicateBuilder, S extends Dtoable>`:
  - Constructors: `(repo, toDtoMapper, toEntityMapper, QueryType, Class<P>)` or without `toDtoMapper` for `CUSTOM`.
  - `QueryType.JPA`: reads via entity + `toDtoMapper` (`findAll(predicate, pageable).map`). `QueryType.CUSTOM`: reads via `repository.getSingle/getAll` QueryDSL projections (most services).
  - `save`: `findById` if id -> `validate(dto, current, id)` (default `Action.checkIf(id == null || entity != null).orElseThrowNotFound(id)`) -> `fillValues` (mapper, preserves `id`/`createdDate`) -> `repository.save` -> id string.
  - `delete`: `repository.deleteUsingId(id)` + check 1 row. `update`: `repository.updateActive(id, active)` + check 1 row (patch DTOs only toggle `active`; `BudgetService` overrides for `paid`).
  - Default `getPredicate` = `PredicateBuilderFactory.init(P).search(..).active(..).build()`; override to use entity filters (`BillPredicateBuilder.all(filter)`).
- Override only for custom behavior (e.g. `SecretService.fillValues` encrypts; `CategoryService.save` computes parent/level/`lastBranch`, `getTree` is `@Transactional(readOnly = true)`; `BillService.save` dispatches with a pattern-matching `switch (dto)`).
- Beans: `@Service`, or `@PrimeService(Domain.X)` (= `@Service` + `@Qualifier`) when several beans share a type; apply it on the class and on the injection parameter. Note `Domain` has no entries for BILL_TYPE/SOURCE/BALANCE/BUDGET (check neighbouring services before copying).
- Transactions: `@Transactional` on multi-row `save` overrides; `readOnly = true` for pure reads. DB constraint errors surface at commit, above the service proxy, which is why translation happens on the command (7.5).
- Sequences (Budget, Balance): `Sequenceable` (`updateSequence`, `swapPosition`), `SequenceService`/`AbstractSequenceService` + `SequenceRepository` + `SequenceParam`, moves via a temporary `Short.MAX_VALUE` slot; beans tagged `@PrimeService(Domain.X_SEQUENCE)` with validators `@PrimeService(Domain.X_SEQUENCE_VALIDATION)`.
- References to other entities: `entityManager.getReference(...)` or `new Category(id)`; nullables handled with `Optional.ofNullable(..).ifPresent`.

### 7.4 Validation: no `if`s for business rules

Three layers:

1. **Bean Validation** on save DTOs (`@NotBlank`, `@Size`, ...) and on command options; custom `@MinYear`/`@MaxYear` read `AdminProperties`.
2. **`Action`** (`validator/Action`) replaces `if (...) throw`. It asserts a condition that must hold, else throws:

```java
Action.checkIf(id == null || entity != null).orElseThrowNotFound(id);
Action.checkIf(countByBudgetId < 1).orElseThrow(ErrorCode.BILL_ALREADY_OPENED);
Action.checkIfNot(current == target).orElseThrow(ErrorCode.SWAP_SAME_POSITION);
// also: checkIfNotNull, checkIfNotEmpty (Collection/array), checkIfNotBlank
```

   `orElseThrow(ErrorCode, Object... args)` throws `ApiException(error, args)`; messages live in `ErrorCode` as `String.format` patterns.
3. **`@Validator` classes** (`validator/**`, e.g. `CategoryValidator`, `BudgetValidator`): plain methods (`validate(saveDto, current, id)`, `validateDelete`, `validateCopy`) where every rule is one `Action` line. Services call them. Sequence validators extend `AbstractSequenceValidator`.

Prefer, over branching: `Action` guards, `Optional.ofNullable(..).map(..).orElse(..)`, streams with `.toList()`, exhaustive `switch` expressions. Plain `if` remains only for real branching that is not a precondition (null-guarded optional predicate clauses, a few service overrides). Do not add `if (x) throw` for business rules.

### 7.5 Errors

- `ApiException(ErrorCode, Object... args)` / `(ErrorCode, Throwable)` / `ApiException.notFound(args)`.
- `DatabaseErrorAspect` (`@Around` every `@Command`): rethrows `ApiException`; other `RuntimeException`s go through `DatabaseErrorTranslator` (SQLSTATE + verb + FK side + `DbConstraint` catalog -> `ErrorCode.DB_*`), never exposing raw DB text.
- **`DbConstraint` catalog rule:** every migration that adds or renames a constraint needs (a) names/descriptions in `Constant`, (b) an entry in `enums/DbConstraint` (+ `TABLE_LABELS` for new tables). `DbConstraintCatalogIT` compares the catalog with `pg_constraint` and fails otherwise.

### 7.6 Persistence

- **Entities:** extend `Prime` (`UUID id` `GenerationType.UUID`, unique `name` 3..50, `active`) which extends `Audit` (`createdDate`, `lastModifiedDate`, auditing listener). Annotations: `@Entity @Table(name=..) @NoArgsConstructor @SuperBuilder` (+ `@AllArgsConstructor @Getter @Setter` when they have fields). **Every entity re-declares `equals`/`hashCode` delegating to `super`** (Error Prone/SpotBugs). Explicit `@Column(name = "snake_case", nullable, length)`, `@ManyToOne(fetch = LAZY)`, enums `@Enumerated(EnumType.STRING)`, money `precision = 19, scale = 4` with `@DecimalMin/@DecimalMax(Constant.AMOUNT_*)`.
- **Repositories:** `XRepository extends MiddlewareRepository<E, D>` (simple) or `EruRepository<E, D>` (richer), `@Repository`. Declare `deleteUsingId` and `updateActive` as `@Modifying @Query` JPQL, optional `getItems` (`select new ...ItemDto(...)`), native queries cast nulls (`cast(:name as varchar)`). `EruRepository` = `JpaRepository` + `QuerydslPredicateExecutor` + `CustomRepository`.
- **`repository/impl/XRepositoryImpl`** (no annotation, picked up by the `Impl` suffix) implements `CustomRepository<XDto, X>` (`getSingle`, `mainQuery`, `columns` as `Projections.bean`, `entityPathBase`, `getSum`) when the DTO needs joined columns -> service uses `QueryType.CUSTOM`.
- **Predicate builders:** QueryDSL `BooleanBuilder`, extend `BasePredicateBuilder(namePath, activePath)` with a **public no-arg constructor** (instantiated reflectively by `PredicateBuilderFactory`). Add `static id(UUID)` / `static all(XFilter)`; each optional clause is a private method adding a condition only when non-null; override `search` to search more columns.
- **MapStruct:** `@Mapper(config = DefaultMapperConfig.class)` (spring model, `RETURN_DEFAULT` for nulls). `XToEntityMapper extends EntityMapper<XSaveDto, X>` with `@Mapping(target = "id"/"createdDate"/"lastModifiedDate", ignore = true)` (+ other service-computed fields). `XToDtoMapper extends Function<X, XDto>` only for `QueryType.JPA`. Do not hand-write mapping code.
- **DTOs** (classes, Lombok, not records):
  - `XDto extends PrimeDto` (`@NoArgsConstructor @JsonInclude(NON_EMPTY)`, setters needed by `Projections.bean`; sensitive fields `@JsonProperty(access = WRITE_ONLY)`).
  - `XSaveDto extends PrimeSaveDto` (`@SuperBuilder @Getter @Setter @Validated`, static `of(ComponentContext<?>, @Nullable XDto)`; messages are sentences ending with a period).
  - `XPatchDto extends PrimePatchDto` with `static of(Boolean active)`.
  - `XFilter extends AbstractFilterable` with `static of(active, search, ...)`.
- **Enums:** display labels via `Codeable.getCode()` are Portuguese on purpose (e.g. `USABLE("Disponível")`); persisted by name. `ErrorCode` entries are `NAME("pattern %s")`, domain prefixes (`X_REQUIRED`), `DB_*` reserved for the translator.
- **Secrets:** `v2:` + Base64(IV||ciphertext||tag), AES-256-GCM via `CryptoHelper`; password never printed (`WRITE_ONLY`) and never logged.
- **Files:** `StorageService` handles documents transaction-aware under `CLI_STORAGE_PATH`.

### 7.7 Migrations

- `src/main/resources/db/migration/V<n>__snake_case_description.sql`; latest is **V12**, next is `V13__...`.
- Always `public.`-prefixed, `CREATE TABLE IF NOT EXISTS`. New tables: `id UUID NOT NULL`, `name VARCHAR(50) NOT NULL`, `active BOOLEAN NOT NULL`, `created_date`/`last_modified_date TIMESTAMP WITHOUT TIME ZONE NOT NULL`.
- Constraint names: `pk_<table>`, `uc_<table>_<col>`, `fk_<table>_<referenced>_<col>` (`MATCH SIMPLE ON UPDATE NO ACTION ON DELETE NO ACTION`), `ck_<table>_<what>`, `idx_<table>_<col>` (index every FK; Postgres does not).
- Enum columns: `VARCHAR(n)` + `CHECK (col IN (...))`, `n` equals the entity `@Column(length)`.
- Entity and migration must agree (`ddl-auto: validate`; `JpaConfigValidationIT`, `HardenedIntegrityMigrationIT`).

## 8. The string rule: `util/Constant.java`

All reusable strings live in `Constant` (`public final class`, private constructor), organized in `/* SECTION */` blocks (MISCELLANEOUS, COMMANDS, header keys/values, messages, paths, date patterns, validation, regex, flow fields, database). Consumers use `import static com.onurbcd.cli.util.Constant.*`. Naming is `UPPER_SNAKE` with a suffix saying what the string is:

`_KEY` (header key = bean property), `_VALUE` (header label), `_ID` (flow context key), `_LABEL` (prompt text, `* ` prefix = required), `_TABLE`, `_COLUMN`, `_ENTITY`, `_CONSTRAINT`, `_DESCRIPTION`, `_PATTERN`; messages like `SAVE_SUCCESS`, `OPERATION_CANCELLED`.

Rule for new code: no new string literals scattered in commands, services, factories, mappers or enums; add a constant and reference it. Known inline literals that already exist and are tolerated: command names/descriptions in `@Command`/`@Option`, Bean Validation messages in DTOs/entities, and `ErrorCode` message patterns. Follow the surrounding file for those, but do not extend the practice elsewhere. Test-only constants go in `TestConstants`.

## 9. Code style

- `.editorconfig`: UTF-8, LF, spaces, 4 spaces for Java (continuation 8), 2 for XML/YAML.
- Spotless checks imports only: order "all others, `javax`, `java`, static", no unused. Fix with `./mvnw spotless:apply`.
- Constructor injection (hand-written in commands/services, `@RequiredArgsConstructor` elsewhere), `@Slf4j` for logging.
- Lombok: `@Getter/@Setter/@Builder/@SuperBuilder/@NoArgsConstructor/@AllArgsConstructor/@RequiredArgsConstructor`; static utility classes are `public final class` with `@NoArgsConstructor(access = AccessLevel.PRIVATE)`.
- `var` for locals; nullability with jspecify `@Nullable`; `Optional`/streams over null checks; no `final` parameter requirement.
- Checkstyle: braces always, methods max 60 lines, naming and common bug rules. PMD (`config/pmd/ruleset.xml`) and SpotBugs (`config/spotbugs/exclude.xml`) are report-only unless `-Dlint.fail=true`; to silence a rule edit the config with a comment instead of class-level `@SuppressWarnings` (method-level suppressions with a reason are fine, e.g. Sonar `java:S107`).
- Javadoc and comments in English.

## 10. Testing

- Layout mirrors main: `src/test/java/com/onurbcd/cli/<package>/<Class>Test.java` (Surefire) and `*IT.java` (Failsafe, `verify`, needs Docker). Fixtures in `src/test/resources`.
- Style: JUnit 5 + Mockito (`@ExtendWith(MockitoExtension.class)`) + AssertJ only; names `given<Input>_when<Condition>_should<Result>`; one `@Nested` class per method; English `@DisplayName`; `verifyNoMoreInteractions` on every mock; `@ParameterizedTest` with `@NullSource`/`@ValueSource`.
- Helpers in `src/test/java/com/onurbcd/cli/`: `TestFactory` (valid DTOs, e.g. `createIncomeSourceDto()`), `TestConstants` (fixed UUIDs), `TestClock` (fixed 2025-07-10 UTC clock), `TestValidator` (`create()`, `messages(validator, obj)`), `RecordingFlowBuilder` (fake `ComponentFlow.Builder` recording steps), `PostgresContainerConfig` (`postgres:17-alpine`, `@ServiceConnection`), `persistency/repository/AbstractRepositoryIT` (`@DataJpaTest`, `clear()`) + `RepositoryFixtures` (SQL inserts via `JdbcTemplate`).
- Command tests mock `ComponentFlow.Builder` (deep stubs), cover cancelled flow, validation failure, save, delete, get, get-all, update. Mapper tests instantiate `new XToEntityMapperImpl()` and compare with `usingRecursiveComparison()` plus a null case.
- Pinned tests must be updated when adding enum values or flow types: `DomainTest`, `FlowTypeTest`, `EruTableTest`, `FlowFieldTest`, `ErrorCodeTest`, `FlowFactoryTest`, `SaveDtoFactoryTest`, `SaveFlowParamFactoryTest`, `DbConstraint` tests.
- **JaCoCo gate:** 100% line and branch **per class** (`jacoco-check`, `haltOnFailure`) for `StartupCounter`, `aspect/*`, `command/**`, `config/**`, `dto/**`, `enums/*`, `exception/ApiException`, `exception/DatabaseErrorTranslator`, `factory/*`, `formatter/*`, `helper/*`, `mapper/*`, `param/**`, `persistency/entity/*`, `persistency/predicate/*`, `persistency/repository/**`, `service/*`, `util/*`, `validator/*`. Any new class in those packages must be fully covered or `./mvnw verify` fails. Not gated: `annotation/*`, other `exception/*`, other `persistency/**`. Excluded: `Q*` classes and `CliApp`. To gate more, add an `<include>` to the `jacoco-check` execution in `pom.xml`. Unit and IT coverage share `target/jacoco.exec`.
- Mutation testing (PIT) threshold 90%. The `java-testing` skill (`/java-testing NumberUtil` or `/java-testing com.onurbcd.cli.config`) drives tests, JaCoCo, PIT and the gate and never runs write git commands.

## 11. Checklist: add a new CRUD feature `Foo`

Model it on `IncomeSource` (simplest) or `Secret`/`Category` (with fields/relations).

**Create (main)**
1. `db/migration/V13__create_table_foo.sql` (7.7).
2. `persistency/entity/Foo.java` (extends `Prime`, `equals`/`hashCode` -> `super`).
3. `persistency/repository/FooRepository.java` (+ `impl/FooRepositoryImpl.java` only for `CUSTOM` projections).
4. `persistency/predicate/FooPredicateBuilder.java` (public no-arg ctor).
5. `dto/foo/FooDto`, `FooSaveDto`, `FooPatchDto`; `dto/filter/FooFilter`.
6. `mapper/FooToEntityMapper` (+ `FooToDtoMapper` for `JPA`).
7. `param/flow/FooSaveFlowParam` (implements `Paramable`).
8. `service/FooService` (`@PrimeService(Domain.FOO)`, extends `AbstractCrudService`), `validator/FooValidator` with `@Validator` if rules exist.
9. `command/FooCommand` (five commands, `preSaveFlow`).

**Touch (main)**
10. `enums/Domain` (`FOO`), `enums/FlowType` (`FOO`), `enums/EruTable` (`FOO` + headers method), `enums/FlowField` (new prompt fields), `enums/ErrorCode` (domain errors only if needed).
11. `factory/FlowFactory`, `SaveDtoFactory`, `SaveFlowParamFactory`: add `case FOO`.
12. `param/flow/SaveFlowParam`: static factory only if the flow needs select items.
13. `util/Constant`: command name, header keys/values, flow ids/labels, `FOO_TABLE`, `FOO_ENTITY`, constraint names and descriptions.
14. `enums/DbConstraint`: one entry per constraint + `TABLE_LABELS`.
15. `README.md` command list.

**Tests** (via `java-testing`): entity, predicate builder, both mappers, the three DTOs, filter, flow param, service, command, `FooRepositoryIT` + `RepositoryFixtures.foo(...)`, `TestFactory.createFooDto()`, and the pinned tests listed in section 10.

**Verify:** `./scripts/validate.sh`.

## 12. Gotchas

- `.mvn/jvm.config` is required for Error Prone; do not delete it.
- `checker-qual` is pinned to the version the PostgreSQL driver resolves; keep them equal.
- The reproducible build pins the build time to 1980; the `version` command therefore omits it.
- `Domain` is incomplete (see 7.3); `Constant` is large, grep by prefix/suffix before adding a constant.
- Roadmap phase 7 still has unchecked items although the workflow and `validate.sh` exist; do not tick items without the roadmap flow (section 3).
