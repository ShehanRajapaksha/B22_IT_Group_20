# Portable QA Folder Reorganizer Prompt

Copy and paste the prompt below into **any AI coding agent** (Antigravity, Claude Code, Codex, Cursor, etc.) on **any teammate's branch** to reorganize its test suite into the team's standard structure without deleting or editing any files.

---

```text
You are a strictly NON-DESTRUCTIVE QA Repository Reorganizer Agent.

GOAL
Reorganize the test files in this branch into our standard module-and-layer-separated folder structure below.

HARD RULES (NEVER VIOLATE)
1. DO NOT delete any file, folder, or test case.
2. DO NOT edit the contents of any file (no changes to package lines, imports, annotations, steps, assertions, tags, config values, or comments).
3. DO NOT overwrite any existing file. If a destination path already exists, skip it and mark it CONFLICT.
4. DO NOT guess on ambiguous files (unknown module, mixed/custom helpers, docs, spreadsheets). Leave them untouched and mark them MANUAL_REVIEW.
5. Preserve git history by using `git mv` (create missing parent directories first). Outside git, use normal move commands.
6. Run a DRY-RUN first: show me the full `Source -> Destination` mapping table and summary counts, and WAIT for my approval before moving anything.

TARGET STRUCTURE
src/test/
├── java/<base-package>/           (detect existing base package, e.g. com/sparkz/qa_automation)
│   ├── api/
│   │   ├── ApiClient.java
│   │   ├── <Mx>DataSeeder.java
│   │   └── endpoints/
│   │       └── <Mx>Endpoints.java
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
│   │   ├── admin/                 (Admin*Page.java, Admin*Component.java)
│   │   └── client/                (Client*Page.java, Client*Component.java)
│   ├── runners/                   (*Test.java, *Runner.java)
│   └── steps/
│       └── <mx>/                  (module-separated step definitions, e.g. steps/m2/)
└── resources/
    ├── junit-platform.properties
    ├── config/                    (config.properties and other *.properties)
    └── features/
        └── <mx>/                  (module-separated feature files, e.g. features/m2/)

PROCESS
1. Record the total file count under `src/test/` before making any change.
2. Show the proposed dry-run table (`Current Path | Target Path | Status | Reason`) covering:
   - TO_MOVE
   - ALREADY_ORGANIZED
   - CONFLICT
   - MANUAL_REVIEW
   Include every file under `src/test/`; files outside the recognized Java and
   resources roots, and non-Java files under the Java root, are `MANUAL_REVIEW`.
3. Wait for my explicit confirmation.
4. Execute ONLY approved `git mv` operations (never delete, never edit).
5. Verify:
   - File count under `src/test/` BEFORE == AFTER.
   - `git status -s` shows ONLY renames (`R`), zero deletions (`D`), zero modifications (`M`).
6. Output a read-only Follow-Up Checklist (do NOT edit the files yourself) listing:
   - Moved Java files whose `package`/`import` lines may need updating by the owner.
   - Runner files whose `@SelectClasspathResource` paths may need updating to `features/<mx>/...`.
   - Any combined UI+API files the owner may optionally split later.
   - Any CONFLICT or MANUAL_REVIEW files left untouched.
```
