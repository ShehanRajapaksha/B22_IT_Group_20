# Target QA Folder Structure & Classification Rules

## Design Philosophy

1. **Separated by module (`m1`, `m2`, ...):** Each team member/module owns isolated feature files, step definitions, endpoints, seeders, and runners so branches merge cleanly without colliding.
2. **Separated by test layer (UI vs API):** Within each module, UI and API tests live in separate files and separate runners so they can be executed, maintained, and debugged independently.
3. **Shared infrastructure in dedicated flat folders:** Common helpers (`ApiClient`, `DriverManager`, `TestConfig`, `TestContext`, `Hooks`, `BasePage`) live outside module folders so every module reuses them.
4. **App-area Page Objects:** Page Objects are grouped under `pages/admin/` and `pages/client/` with `pages/BasePage.java` shared at the root of `pages/`.
5. **Non-test artifacts untouched:** Root files (`pom.xml`, `HELP.md`, `mvnw`, docs, PDFs, Word bug reports, `.vscode/`, `.mvn/`) stay where they are.

## Standard Directory Tree

```text
src/test/
├── java/<base-package>/                  # e.g., com/sparkz/qa_automation
│   ├── api/
│   │   ├── ApiClient.java
│   │   ├── <Mx>DataSeeder.java           # module-specific API data seeders
│   │   └── endpoints/
│   │       └── <Mx>Endpoints.java        # module-specific endpoint constants
│   ├── config/
│   │   ├── CucumberSpringConfig.java
│   │   ├── DriverManager.java
│   │   └── TestConfig.java
│   ├── context/
│   │   └── TestContext.java
│   ├── hooks/
│   │   └── Hooks.java
│   ├── pages/
│   │   ├── BasePage.java
│   │   ├── admin/
│   │   │   └── Admin*Page.java           # (and Admin*Component.java)
│   │   └── client/
│   │       ├── Client*Page.java
│   │       └── Client*Component.java
│   ├── runners/
│   │   ├── <Mx>ApiTest.java              # API suite runner per module
│   │   ├── <Mx>UiTest.java               # UI suite runner per module
│   │   └── *Runner.java                  # legacy/combined runners kept intact
│   └── steps/
│       └── <mx>/                         # lowercase module folder (e.g., m1)
│           ├── <Mx>ApiSteps.java
│           └── <Mx>UiSteps.java
└── resources/
    ├── junit-platform.properties
    ├── config/
    │   └── config.properties             # (and *.properties config files)
    └── features/
        └── <mx>/                         # lowercase module folder (e.g., m1)
            ├── <mx>_api.feature
            └── <mx>_ui.feature
```

## Classification Rules (Evaluated Top to Bottom)

### Java files under `src/test/java/`

| Pattern (case-insensitive) | Destination | Notes |
|---|---|---|
| `*Endpoints.java` | `api/endpoints/` | Endpoint constant classes |
| `*DataSeeder.java`, `*Seeder.java` | `api/` | API baseline data seeders |
| `ApiClient.java`, `*ApiClient.java`, `*ApiHelper.java` | `api/` | Shared API client utilities |
| `CucumberSpringConfig.java`, `DriverManager.java`, `TestConfig.java`, `*Config.java` | `config/` | Test configuration & driver setup |
| `TestContext.java`, `*Context.java` | `context/` | Scenario-scoped state |
| `Hooks.java`, `*Hooks.java` | `hooks/` | Cucumber `@Before`/`@After` hooks |
| `BasePage.java` | `pages/` | Shared Page Object base class |
| `Admin*Page.java`, `Admin*Component.java` | `pages/admin/` | Admin App Page Objects |
| `Client*Page.java`, `Client*Component.java` | `pages/client/` | Client App Page Objects |
| `*Test.java`, `*TestRunner.java`, `*Runner.java` | `runners/` | JUnit / Cucumber suite runners |
| `*Steps.java`, `*StepDefs.java`, `*StepDefinitions.java` with module match `m<N>` | `steps/m<n>/` | Module-separated step definitions |
| `*Steps.java`, `*StepDefs.java`, `*StepDefinitions.java` without module match | `MANUAL_REVIEW` | Do not guess module folder |
| Any other `.java` file | `MANUAL_REVIEW` | Leave in place and report |

### Resource files under `src/test/resources/`

| Pattern (case-insensitive) | Destination | Notes |
|---|---|---|
| `junit-platform.properties` | `src/test/resources/` | Root of test resources |
| `config.properties`, `*.properties` (other than `junit-platform.properties`) | `src/test/resources/config/` | Runtime configuration |
| `*.feature` with module match `m<N>` | `src/test/resources/features/m<n>/` | Module-separated features |
| `*.feature` without module match | `MANUAL_REVIEW` | Do not guess module folder |
| Any other resource file | `MANUAL_REVIEW` | Leave in place and report |

### Other files under `src/test/`

- Non-Java files under `src/test/java/` and files outside `src/test/java/` or
  `src/test/resources/` are `MANUAL_REVIEW`. Include them in the inventory and
  leave them untouched.

## Handling Edge Cases

- **Combined UI+API files** (e.g., `M2Steps.java`, `m2.feature`): Move to `steps/m2/` or `features/m2/` without splitting or editing them. Mention in the Follow-Up Checklist that splitting UI and API into separate files is optional and must be done manually by the branch owner.
- **Duplicate filenames / collisions:** Never overwrite or rename files silently. Mark as `CONFLICT`, leave in place, and report both paths.
- **Files outside `src/test/`:** Leave completely untouched.
- **Empty leftover folders:** Leave them unless the user explicitly asks to clean them up (no deletions!).
