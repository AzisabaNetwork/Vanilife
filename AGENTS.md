**Agents Guide**
- Purpose: short, actionable instructions for automated coding agents operating in this repo
- Location: run all commands from repository root; use `./gradlew` (wrapper) to ensure the correct Gradle/JDK/tooling

- Important: this repository is a multi-module Kotlin/Java Gradle project (Paper/Folia fork). The build uses Java toolchain 21; tests and run tasks expect JDK 21.

- Quick commands
  - Build everything: `./gradlew build` (use `--parallel` for faster builds where appropriate)
  - Run checks only: `./gradlew check`
  - Run tests for a specific subproject: `./gradlew :plugins:plugin-island:test`
  - Skip tests while building: `./gradlew build -x test`
  - Run a development server (Folia): `./gradlew :folia-server:runDevServer`
  - Run an assembled server: `./gradlew :folia-server:runServer`
  - List available tasks: `./gradlew tasks --all`
  - Note: `:folia-server:runServer` and `:folia-server:runDevServer` are configured to depend on plugin shadow JAR tasks (see root `build.gradle.kts` `gradle.projectsEvaluated` block). When run, generated plugin JARs are passed to the server via `--add-plugin` arguments.

- Running a single test (recommended way)
  - Run a single test class in a subproject (Gradle + JUnit 5):

    ```bash
    ./gradlew :plugins:plugin-island:test --tests "net.azisaba.vanilife.island.leveling.score.ScoringRuleTest"
    ```

  - Run a single test method:

    ```bash
    ./gradlew :plugins:plugin-island:test --tests "net.azisaba.vanilife.island.leveling.score.ScoringRuleTest.multiplierRecoversLinearlyOverTime"
    ```

  - Notes:
    - Use the fully qualified class name. Surround the `--tests` pattern with quotes to avoid shell expansion.
    - Gradle's `--tests` supports patterns/wildcards (e.g. `*Scoring*`).
    - Some projects (notably `:folia-server`) configure `useJUnitPlatform { excludeTags("Slow") }` in their `test` task. By default slow tests will be skipped there.
    - If a test task adds JVM agents (mockito agent for Java 21) or other `jvmArgumentProviders`, the task configuration will inject them automatically — prefer the Gradle task above over running tests with raw `java`.
    - For example, `:folia-server` and `:folia-api` register a `mockitoAgent` configuration and use a `MockitoAgentProvider` added to `tasks.test`'s `jvmArgumentProviders`, so `-javaagent:` arguments are injected automatically (see `folia-server/build.gradle.kts` and `folia-api/build.gradle.kts`).

- Debugging tests
  - Run with stacktrace and verbose logging: add `--stacktrace --info` or `--debug` to your Gradle command.
  - IDE: use IntelliJ's Run gutter for quick single-test execution and debugging.

- Lint & formatting
  - ktlint (via `org.jlleitschuh.gradle.ktlint`) is applied to every project under `plugins/` and runs as part of `./gradlew check` (and therefore `./gradlew build` and CI).
  - Rules live in the root `.editorconfig` (`ktlint_code_style = intellij_idea`). Purely layout-related wrapping/trailing-comma rules and `max-line-length` are disabled there because the existing code does not follow them; re-enable them once the code is cleaned up.
  - Commands:
    - Lint all plugins: `./gradlew :plugins:ktlintCheck` (or a single plugin: `./gradlew :plugins:plugin-island:ktlintCheck`)
    - Auto-fix: `./gradlew :plugins:ktlintFormat`
  - Java code (server/API) is checked by Paper's checkstyle setup instead; `net/azisaba/vanilife/**` in `:folia-api` is excluded from checkstyle.
  - detekt is not configured yet.
  - Import rules: avoid wildcard imports (`*`), group and order imports sensibly (standard library -> third party -> project), and keep imports alphabetized inside groups.

- Code Style Guidelines (applies to Kotlin & Java plugin code)
  - Language & tooling
    - Kotlin is the primary language for plugin code under `plugins/`.
    - Java code exists (server/upstream). Keep Java changes idiomatic to the surrounding code style.
    - Use the Gradle wrapper `./gradlew` and Java toolchain (Java 21) defined by the build scripts.

  - Formatting
    - Use 4-space indentation.
    - Opening brace on same line (Kotlin default style).
    - Keep lines reasonably short (wrap at ~120 chars).
    - Use the IDE formatter or a project ktlint configuration if added.

  - Imports
    - No wildcard imports. Be explicit.
    - Group imports with a blank line between standard library (kotlin/java), third-party (org/, com/, io/), and project-local packages (`net.azisaba.*`).
    - Keep imports alphabetized within each group.

  - Naming
    - Packages: lower case dot-separated (already `net.azisaba.vanilife.*`).
    - Classes/objects: UpperCamelCase.
    - Functions / properties: lowerCamelCase.
    - Constants (public `const val`): UPPER_SNAKE_CASE inside companion objects or top-level objects.
    - Test class names: `<Thing>Test` for unit tests and `*TestSuite` for suites.

  - Types & nullability (Kotlin)
    - Prefer `val` over `var`. Use `var` only when mutation is required.
    - Prefer explicit return types for public functions and members; internal/private functions may omit when obvious.
    - Embrace Kotlin nullability: prefer `?.`, `?:`, `let`, and `requireNotNull` where appropriate; avoid unchecked platform-type assumptions when interacting with Java APIs.

  - Error handling & logging
    - Do not use `e.printStackTrace()` in plugin code. Instead, log contextual information and the exception.
      - Example (preferred): `plugin.logger.log(Level.SEVERE, "Failed to update hologram UUID in repository", e)`
    - Catch the most specific exception possible. Avoid catching `Throwable` unless you need to guard a boundary and explicitly document why.
    - Do not swallow exceptions silently. Log and either handle or rethrow.
    - Avoid leaking secrets into logs.

  - Coroutines & concurrency
    - This project uses coroutines and Folia region dispatchers in plugin code (see `plugin.launch(plugin.regionDispatcher(loc))`).
    - When interacting with Folia/async server internals, schedule actions on the correct dispatcher (region/world thread) rather than running blocking logic on caller threads.
    - Prefer structured concurrency: tie coroutine lifecycles to plugin lifecycle where appropriate and close resources explicitly.

  - Dependency Injection
    - Use Koin for DI as in plugin Main classes. Start/stop the `KoinApplication` in `onEnable`/`onDisable` and keep registrations minimal and explicit.

  - Public API & documentation
    - Add KDoc to public API surface. Keep comments for non-obvious algorithms only.
    - Avoid TODOs without ticket/issue references.

  - Tests
    - Use JUnit 5 (junit-jupiter); tests are configured with `useJUnitPlatform()` in server modules.
    - Tag slow/integration tests with `@Tag("Slow")` and be mindful that `:folia-server:test` excludes that tag by default.
    - Keep tests hermetic when possible (mock external services). The build already wires a Mockito javaagent for certain test tasks.

- Git / commits
  - Follow existing commit message style in the repo (conventional-ish: `fix(module): short description`).
  - Do not rewrite or amend commits unless explicitly required and coordinated with repo owners.

- Folia upstream
  - `ver/26.3` follows PaperMC/Folia `ver/26.3.x` by merge (never rebase), so GitHub can tell it is up to date.
  - `.github/workflows/sync-upstream.yml` merges upstream daily: Folia's patches are taken as-is and the Vanilife patches stay after the upstream patch they followed (`.github/scripts/sync_upstream_patches.py`, which also renumbers them). If patches apply and the build passes, it pushes to `ver/26.3` and starts the Release workflow.
  - Do not edit Folia's own patches; the sync stops when one differs from upstream. Put Vanilife changes in Vanilife patches.
  - When the sync fails, it opens the issue "Folia upstream sync failed" (closed again by the next successful sync). If it failed after merging (patches no longer apply or the build breaks), the merge is also left on `chore/sync-upstream-folia-failed` with a pull request: fix the Vanilife patches there and merge it with a merge commit (not squash).

- Files and locations that matter (quick map)
  - Root build: `build.gradle.kts`
  - Version catalog: `gradle/libs.versions.toml`
  - Folia/server project: `:folia-server` (tasks: `runServer`, `runDevServer`, `test`)
  - Plugins live under `plugins/` (e.g. `:plugins:plugin-island`, `:plugins:plugin-npc`)

- Cursor/Copilot rules
  - Cursor rules (.cursor/rules/ or .cursorrules): none found in repo.
  - Copilot instructions (.github/copilot-instructions.md): none found in repo.

- Troubleshooting hints
  - If tests warn `SLF4J(W): Defaulting to no-operation (NOP) logger implementation` add a test logging binding (e.g. `org.slf4j:slf4j-simple`) to the test runtime or configure logger inside tests.
  - If Gradle fails with a JDK mismatch, ensure JDK 21 is used or rely on `./gradlew` which uses the configured Java toolchain.
  - If a test hangs, run the test class directly from IntelliJ with debugger to inspect threads, or rerun Gradle test with `--debug` and `--stacktrace`.

- If you change formatting or static analysis rules
  1. Add the tool (ktlint/detekt/spotless) to the Gradle build and wire into `check`.
  2. Update this `AGENTS.md` with the exact commands for CI and local runs.

- Existing unit tests (examples to follow)
  - `:folia-api` — `net.azisaba.vanilife.SeasonTest` (season / sub-season detection, resource world keys). Date-dependent logic takes a `Month`/`LocalDate` (`Season.of`, `Season.Stage.of`, `Season.Sub.of`, `Season.resourceWorldKeyAt`) so it can be tested without the system clock.
  - `:plugins:plugin-island` — `IslandLevelPredicateTest`, `LevelUpRequirementProviderTest`, `ScoringRuleTest` (island level conditions, level-up requirement curves, score decay/recovery).
  - Plugin modules get JUnit 5, `kotlin("test")`, `:folia-api` and kotlinx coroutines/serialization on their test classpath from `plugins/build.gradle.kts`; add tests under `src/test/kotlin` and run them with `./gradlew :plugins:<module>:test`.

Appendix: Example single-test invocations (copy/paste)

  - Class
    `./gradlew :plugins:plugin-island:test --tests "net.azisaba.vanilife.island.leveling.score.ScoringRuleTest"`
  - Method
    `./gradlew :plugins:plugin-island:test --tests "net.azisaba.vanilife.island.leveling.score.ScoringRuleTest.multiplierRecoversLinearlyOverTime"`

If anything in this document is unclear or you need a change to tooling (add ktlint/detekt, configure CI linting, or add a recommended gradle task), update this file and add a short PR explaining why.
