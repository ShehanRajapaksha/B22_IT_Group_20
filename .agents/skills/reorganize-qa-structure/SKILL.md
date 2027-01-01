---
name: reorganize-qa-structure
description: >-
  Reorganizes any branch's QA automation test files into the standardized
  module-and-layer-separated folder structure (api, config, context, hooks,
  pages/admin, pages/client, runners, steps/<module>, resources/features/<module>)
  WITHOUT deleting any files, deleting any test cases, or editing any file contents.
  Use when the user asks to align, organize, or restructure a branch or project
  into the team's QA folder structure.
---

# Reorganize QA Structure (Move-Only, Non-Destructive)

Reorganizes a branch's test suite into the team's separated module/layer layout while guaranteeing zero deletions, zero lost test cases, and zero edits to file contents.

## Hard Safety Rules (MUST NEVER Be Violated)

1. **NO deletions.** Never run `rm`, `del`, `Remove-Item`, `git rm`, or remove empty folders unless the user separately asks.
2. **NO file content edits.** Never modify the text of any `.java`, `.feature`, `.properties`, `.xml`, or other file. Do NOT change `package` lines, `import` statements, annotations, tags, steps, or assertions.
3. **NO overwrites.** If a destination path already exists with a different file, leave the source file where it is and report it under **Conflicts**.
4. **NO guessing on ambiguous files.** If a file cannot be classified cleanly (unknown module, mixed API+UI helper, docs, test data spreadsheets), leave it in place and list it under **Needs Manual Review**.
5. **Preserve git history.** Use `git mv <source> <destination>` when inside a git repo (creating destination parent folders first with `New-Item -ItemType Directory -Force` / `mkdir -p`). If not in a git repo, use `Move-Item` / `mv`.
6. **Dry-run first.** Always show the complete `Source -> Destination` mapping table and wait for explicit user approval before moving any files.

## Reference Files

- Target layout & classification rules: [target-structure.md](./references/target-structure.md)
- Portable prompt for branches/tools outside Antigravity: [standalone-prompt.md](./references/standalone-prompt.md)
- Read-only Windows PowerShell preview script: [preview-structure.ps1](./scripts/preview-structure.ps1)

## Procedure

### Step 1: Inventory (Read-Only)

1. Confirm the repository root, current git branch, and working tree status (`git status -s`).
2. Run the read-only preview script (on Windows/PowerShell):
   ```powershell
   powershell -ExecutionPolicy Bypass -File .agents/skills/reorganize-qa-structure/scripts/preview-structure.ps1 -RepoRoot .
   ```
   (On macOS/Linux, list all files under `src/test/` and classify them using [target-structure.md](./references/target-structure.md).)
3. Count every file discovered under `src/test/` (before count). Record this number.

### Step 2: Classify & Check Conflicts

For every file under `src/test/`:
- Determine the base Java package root (default: detect from existing `src/test/java/<group>/<artifact>`, e.g., `com/sparkz/qa_automation`).
- Determine the module id (`m1`, `m2`, ..., `m6`) from the file name or parent path (case-insensitive match on `m[0-9]+`).
- Map to the exact target folder from [target-structure.md](./references/target-structure.md).
- Mark files already at their target path as `ALREADY_ORGANIZED`.
- Flag any destination collision as `CONFLICT` (do NOT overwrite).
- Flag any unrecognized file as `MANUAL_REVIEW` (leave in place).

### Step 3: Present Dry-Run Plan & Ask for Approval

Show the user:
1. Summary counts: `Total`, `To Move`, `Already Organized`, `Conflicts`, `Manual Review`.
2. Full table of proposed moves (`Current Path | Target Path | Reason`).
3. Any `Conflicts` and `Manual Review` items with brief notes.
4. Explicit confirmation statement: *"No files or test cases will be deleted, and no file contents will be edited."*

**Stop and wait** for the user to confirm before running any move commands.

### Step 4: Execute Moves Only

After user approval:
1. Create only the required destination parent directories.
2. Move each approved file using `git mv` (or `Move-Item` / `mv` outside git). Do NOT move files marked `CONFLICT`, `MANUAL_REVIEW`, or `ALREADY_ORGANIZED`.
3. Never delete any file or edit any file contents.

### Step 5: Verify Integrity & Emit Follow-Up Checklist

1. Count every file under `src/test/` (after count) and confirm **Before Count == After Count**.
2. Confirm with `git status -s` (or `git diff --name-status`) that **every change is a pure rename (`R`) with 100% similarity** — zero deletions (`D`) and zero content modifications (`M`).
3. Provide a **read-only Follow-Up Checklist** (do NOT apply these edits yourself) listing:
   - Java files whose directory changed and may need their `package` / `import` statements updated by the developer/branch owner so Maven compiles.
   - Runner files whose `@SelectClasspathResource` path may need to match `features/<mx>/<filename>.feature`.
   - Any `CONFLICT` or `MANUAL_REVIEW` files left untouched for the owner to decide.
   - Any root docs/PDFs/spreadsheets intentionally left untouched.
