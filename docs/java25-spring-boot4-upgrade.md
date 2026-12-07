# Runbook: migrating to Java 25 and Spring Boot 4

This runbook guides the upgrade of the project to Java 25, Spring Boot 4 and compatible dependency versions. **Run the commands in a terminal, from the repository root** — the `cli` folder, where `pom.xml` and `mvnw` live.

Before starting, check `git status --short` and preserve your local changes. In the current state of this migration, the POM already declares Java 25, Spring Boot 4.0.9 and Spring Shell 4.0.3. So you are at step 4: do not repeat the earlier steps; continue with the Spring Shell code migration described below. Versions 4.0.9 and 4.0.3 are the stable compatible pair confirmed in the documentation consulted on 2026-11-15. Check the [compatibility matrix](https://github.com/spring-projects/spring-shell/wiki/Spring-Boot-compatibility) again if you resume this runbook later.

## 0. Prepare the work

Check which files are modified:

```bash
git status --short
```

If the output lists files, identify which ones are your migration changes and do not discard them. If you are not on a working branch yet, create one:

```bash
git switch -c chore/java25-spring-boot4
```

Run `git switch -c` only if the worktree is clean and that branch does not exist yet. If you are already on the migration branch, keep working on it. If the worktree is dirty, do not switch branches at this point: preserve the changes and continue in the context where they were made.

## 1. Repeat and record the current build

Check the versions the terminal is using:

```bash
java -version
./mvnw --version
```

The `.mvn/wrapper/maven-wrapper.properties` file in this repository points to Maven 3.10.0. At the time of this review, that is a stable version; Maven 4 is still a pre-release. Do not switch the Wrapper to a preview version. Check the [official Maven release history](https://maven.apache.org/docs/history) before resuming this step in the future.

Run the baseline build:

```bash
./mvnw -DskipTests clean package
```

`clean` removes previously generated files; `package` compiles and packages the application. `-DskipTests` skips running tests — the project does not have Java tests yet.

**Only continue if the command ends with `BUILD SUCCESS`.** If it fails, keep the full output and fix the failure before starting the migration. Dependency resolution errors may be caused by network issues or unreachable repositories; compilation errors point to problems in the project.

## 2. Generate reports of available versions

Run:

```bash
./mvnw versions:display-dependency-updates
./mvnw versions:display-plugin-updates
```

The first report lists newer versions of dependencies; the second does the same for Maven plugins. They are a list to investigate, **not** an instruction to update everything. The report does not necessarily know whether two versions are compatible.

Do not run `versions:use-latest-versions`: that goal changes the POM automatically and can replace libraries managed by Spring Boot with versions that are incompatible with the BOM.

## 3. Migrate to Java 25 and update Boot 3.5 as an intermediate step

This step records the change made when leaving the Java 21 baseline. In the current state, the POM already declares Java 25 and uses `<release>${java.version}</release>`; if that is still true, do not repeat the edit. If you still find Java 21, open `pom.xml` and, in the `<properties>` section, change:

```xml
<java.version>21</java.version>
```

to:

```xml
<java.version>25</java.version>
```

In the `maven-compiler-plugin`, replace these two lines:

```xml
<source>${java.version}</source>
<target>${java.version}</target>
```

with this one:

```xml
<release>${java.version}</release>
```

`release` configures both the language level and the Java APIs allowed during compilation. After saving, run:

```bash
./mvnw -DskipTests clean compile
```

The build should show compilation with `release 25`. If it fails, do not continue: note the first error and fix this step.

Next, bring Boot 3.5 to the latest stable version of the series. OpenRewrite has a recipe for this upgrade. First do a dry run, which **does not change any files**:

```bash
./mvnw -U org.openrewrite.maven:rewrite-maven-plugin:dryRun \
  -Drewrite.recipeArtifactCoordinates=org.openrewrite.recipe:rewrite-spring:RELEASE \
  -Drewrite.activeRecipes=org.openrewrite.java.spring.boot3.UpgradeSpringBoot_3_5
```

Check the result:

```bash
git status --short
git diff
```

`dryRun` writes the patch to `target/rewrite/rewrite.patch`. To read the proposed changes:

```bash
less target/rewrite/rewrite.patch
```

If the proposed changes make sense, apply the recipe:

```bash
./mvnw -U org.openrewrite.maven:rewrite-maven-plugin:run \
  -Drewrite.recipeArtifactCoordinates=org.openrewrite.recipe:rewrite-spring:RELEASE \
  -Drewrite.activeRecipes=org.openrewrite.java.spring.boot3.UpgradeSpringBoot_3_5
```

The `rewrite:run` goal changes the project files; `rewrite:dryRun` only simulates. Review each change:

```bash
git diff
```

Run the build before continuing:

```bash
./mvnw -DskipTests clean package
```

## 4. Migrate to Spring Boot 4 and Spring Shell 4

The Boot 4 recipe can update the Spring Boot parent, properties and some API usages. It **does not update the separate Spring Shell BOM**. First simulate the Boot recipe:

```bash
./mvnw -U org.openrewrite.maven:rewrite-maven-plugin:dryRun \
  -Drewrite.recipeArtifactCoordinates=org.openrewrite.recipe:rewrite-spring:RELEASE \
  -Drewrite.activeRecipes=org.openrewrite.java.spring.boot4.UpgradeSpringBoot_4_0
```

Review the patches in `target/rewrite` and what appears in the log. If you agree, apply:

```bash
./mvnw -U org.openrewrite.maven:rewrite-maven-plugin:run \
  -Drewrite.recipeArtifactCoordinates=org.openrewrite.recipe:rewrite-spring:RELEASE \
  -Drewrite.activeRecipes=org.openrewrite.java.spring.boot4.UpgradeSpringBoot_4_0
```

Then examine the diff:

```bash
git diff
```

### Explicitly update the Spring Shell dependency

In `pom.xml`, the Shell version is defined separately by the `spring-shell.version` property; the Boot recipe does not change that property. For this project's Spring Boot 4.0.9, set the compatible stable Shell version:

```xml
<spring-shell.version>4.0.3</spring-shell.version>
```

This property controls the import of `spring-shell-dependencies`. Important correction: **`spring-shell-starter-jline` does not exist**. The starter with JLine support and the Jansi provider published by Spring Shell is `spring-shell-starter-jansi`. Since this project uses interactive flows and tables, replace the `spring-shell-starter` dependency with:

```xml
<dependency>
    <groupId>org.springframework.shell</groupId>
    <artifactId>spring-shell-starter-jansi</artifactId>
</dependency>
```

Make this replacement on the existing dependency; do not declare `spring-shell-starter` and `spring-shell-starter-jansi` together, because the Jansi starter already depends on the base starter and on the `spring-shell-jline` module. The documentation lists the starters `spring-shell-starter-jansi`, `-jni`, `-jna` and `-ffm`, but no `-jline`. After editing the POM, confirm that the dependency tree includes `spring-shell-jline`:

```bash
./mvnw dependency:tree -Dincludes=org.springframework.shell
```

The Spring Shell 4 starters import the Boot base starter. The Spring Shell/Boot compatibility table pairs the 4.0.x series with each other. [Shell build documentation](https://docs.spring.io/spring-shell/reference/building.html) · [Shell 4 migration guide](https://github.com/spring-projects/spring-shell/wiki/v4-migration-guide) · [Compatibility matrix](https://github.com/spring-projects/spring-shell/wiki/Spring-Boot-compatibility)

### Migrate the Spring Shell code

Read the [Spring Shell 4 migration guide](https://github.com/spring-projects/spring-shell/wiki/v4-migration-guide). In this repository, the migration is a required code change, not just an import swap: there are many commands and usages of flows, context, tables and formatters.

Locate the old usages:

```bash
rg -n "org\.springframework\.shell|@ShellComponent|@ShellMethod|@ShellOption|@ShellCommandGroup|ComponentFlow|ComponentContext|org\.springframework\.shell\.table" src/main/java
```

Migrate the commands following these mappings from the guide, reviewing each signature and command name:

- Replace `@ShellComponent` with a Spring bean, normally `@Component`.
- Replace `@ShellMethod` with `@Command` on methods. The `key` attribute becomes `name`, and `value` becomes `description`; preserve the command name users already know. For example, `@ShellMethod(key = "source-save", value = "Create or update a source.")` becomes `@Command(name = "source-save", description = "Create or update a source.")`. If there were several keys/aliases, pass the names to the `name = { ... }` array and check the option naming rule of Shell 4.
- Replace `@ShellOption` with `@Option` when the value is a named option and with `@Argument` when it is a positional argument. Preserve aliases, required flag, default values and help; do not do a mechanical replacement without reviewing these details.
- When `@Option(required = true)` already requires the user to provide the value, `@NotNull` is redundant for that same check on the command path. Keep `@NotNull` if the method can also be called outside the Shell or if you want to keep Bean Validation as a contract; always keep other constraints, such as `@Min` and `@Max`, because `required` only checks presence.
- Where the code uses `defaultValue = ShellOption.NULL`, remove that special value and mark the new option as `@Option(required = false)`. To receive `null` when the option is omitted, keep the parameter as a reference type (`String`, `UUID`, `Boolean`, etc.); do not use `defaultValue = "null"`, which would be the literal text `null`. In Spring Shell 4, `required` is `false` by default, but writing it explicitly makes the intent clear.
- `ShellOption.NULL` also appears outside annotations and, in those cases, it is not replaced by `@Option`. In `FlowBuilderWrapper`, it was passed as a sentinel text to indicate that the flow has no default value; pass `null` to the `defaultValue`/`defaultSelect` methods and mark the parameters as `@Nullable` when appropriate. In `ParamUtil`, the methods `getLocalDate`, `getString`, `getBigDecimal`, `getEnum`, `getShort` and `getUUID` use the marker to represent the absence of a value used as the initial value of a flow: remove the `ShellOption` import, make those methods return `@Nullable String` and replace `.orElse(ShellOption.NULL)` with `.orElse(null)`. Mark the `*SaveFlowParam` fields that receive these results as `@Nullable`. In `StringUtil.normalizeSpace`, remove the comparison with `ShellOption.NULL`: `StringUtils.isNotBlank(null)` already results in `false`. This way, the flows receive `null` as the absence of a value, without creating another application-level text marker.
- Replace old groupings with `@CommandGroup` and remove `@CommandScan`/`@EnableCommand` if they exist; in Boot 4, command discovery is automatic.
- Update the packages of `ComponentFlow`, `ComponentContext`, tables and formatters according to the guide. The table APIs moved to `org.springframework.shell.jline.tui.table`; the JLine component APIs live under `org.springframework.shell.jline.tui.component`.

The guide documents other breaking changes, including short/long option aliases and class-level command definitions. After migrating the usages, run the compilation below and use the remaining errors to find old references that the search did not cover.

Run:

```bash
./mvnw -DskipTests clean compile
```

Resolve the failures before continuing. The Boot 4 migration may also involve modular starters and updates in JPA/Hibernate, Flyway, PostgreSQL and Jackson. Review the OpenRewrite changes and handle manually the ones the recipe does not make.

When migrating Jackson 2 to Jackson 3, review `EruConfig` manually. If there are custom serializers, `addSerializer` is a method of `SimpleModule`, not a standalone call: create a `SimpleModule`, register the `LocalDate` and `LocalDateTime` serializers in it, and pass the module to `JsonMapper.builder().addModule(...)`. Preserve `LOCAL_DATE_TIME_PATTERN` and `DateTimeFormatter.ISO_LOCAL_DATE` to keep the current JSON format.

## 5. Update the remaining dependencies and plugins

The Spring Boot parent/BOM controls the versions of many dependencies. In the current POM this includes, for example, Spring starters, PostgreSQL, Flyway and Jackson. In general, **remove an explicit version when the BOM already manages that dependency**, instead of overriding the version indicated by Boot.

MapStruct and SpotBugs annotations do not necessarily get a version from the Boot BOM; use the reports from step 2 and confirm the compatible stable versions. JaCoCo is a Maven plugin and must also be updated and reviewed separately. Spring Boot 4.0.9 imports the QueryDSL BOM and manages `querydsl.version`; therefore, do not treat QueryDSL as an unmanaged dependency. Remove explicit versions from the QueryDSL dependencies when the BOM covers the artifacts used, or justify any override.

One specific point of this repository is the `apt-maven-plugin`, which generates the QueryDSL `Q*` classes. The project already uses `annotationProcessorPaths` in the `maven-compiler-plugin` for Lombok and MapStruct, but still keeps the separate APT plugin. To remove it, first add `com.querydsl:querydsl-apt` with the `jakarta` classifier as an annotation processor, using the managed version `${querydsl.version}`. Then remove the `apt-maven-plugin` and its own property. **Confirm that the compilation generates the required `Q*` classes before accepting that removal.** After each group of changes, run:

```bash
./mvnw -DskipTests clean compile
```

If the compilation fails, use the first error as the starting point. Do not update other dependencies while the current step is broken.

For Maven plugins, prefer the versions already managed by the Spring Boot parent when they are adequate. This POM already inherits the `spring-boot-maven-plugin` version; do not pin it manually again. Keep an explicit plugin version, such as JaCoCo, only when the parent does not manage it or when there is a compatibility justification.

## 6. Validate packaging and the application

When the previous checkpoints compile, run:

```bash
./mvnw -DskipTests clean verify
```

To verify start-up and migrations, first confirm that PostgreSQL is running and that the credentials in `.env` (`CLI_DB_USERNAME` / `CLI_DB_PASSWORD`) work in your environment. Then start the CLI:

```bash
./mvnw spring-boot:run
```

In the application, confirm that the shell starts, run `help` and try a representative command that reads or writes data. Leave with `exit` or `quit`. Start-up should also show whether Flyway applied or validated the migrations.

This test depends on the locally configured PostgreSQL. If it cannot connect, that does not confirm a failure in the code migration: first fix the connection or the database.

## 7. Update documentation and roadmap

After confirming the build, packaging and start-up:

- Update the Java requirements and commands in the README, if necessary.
- Update the initial snapshot and the phase 1 items in `roadmap.md`.
- Tick a box as done only if the corresponding verification passed.

**OpenRewrite is an aid, not a validation:** the dry run shows what the recipe intends to change; `run` applies those changes. Reviewing the diff and verifying the build are still necessary. [OpenRewrite Maven plugin documentation](https://docs.openrewrite.org/reference/rewrite-maven-plugin)
