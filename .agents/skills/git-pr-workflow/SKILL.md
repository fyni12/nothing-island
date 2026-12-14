---
name: git-pr-workflow
description: >-
  Enforces a branch-based Git workflow for any significant change in this
  repository. Use this skill whenever you are about to implement a new feature,
  non-trivial bug fix, refactor, or multi-file/architectural change: create a
  dedicated branch, break the work into multiple meaningful atomic commits,
  push the branch to origin, and open a Pull Request against main.
---

# Git Branch & Pull Request Workflow

Use this workflow whenever making a **significant change** to the repository
(features, refactors, non-trivial bug fixes, configuration/dependency updates,
or changes spanning multiple files/components). Do not commit significant
changes directly to `main`.

> **Exception:** Skip this workflow only for trivial, single-line edits or when
> the user explicitly asks to work directly on the current branch without a PR.

## Steps

### 1. Prepare and Create a Feature Branch

1. Check the repository state:
   ```powershell
   git status
   git branch --show-current
   ```
2. If you are on `main` (or another base branch), make sure there are no
   unrelated uncommitted changes, fetch the latest refs if network is
   available, and create a new descriptive branch:
   ```powershell
   git checkout -b <type>/<short-kebab-description>
   ```
   Use a standard prefix:
   - `feat/` — new functionality
   - `fix/` — bug fixes
   - `refactor/` — code restructuring without behavior changes
   - `chore/` — tooling, build, dependencies, maintenance
   - `docs/` — documentation changes
3. If you are already on a dedicated feature branch for the same task, continue
   working on it.

### 2. Implement and Structure Changes Logically

- Implement the change cleanly, keeping concerns separated so they can be
  committed in logical, self-contained increments.
- Avoid modifying or staging unrelated files (such as `.idea/` or
  `local.properties`).

### 3. Verify Before Committing

- Review `git status` and `git diff` to ensure only intended changes are
  present.
- Run relevant verification commands when applicable (for example,
  `.\gradlew.bat test` or `.\gradlew.bat assembleDebug`).

### 4. Create Multiple Meaningful Commits

Split the work into **several small, cohesive, atomic commits** rather than a
single monolithic commit. Group changes by logical unit (for example: domain
models/logic, UI/components, tests, configuration/docs).

1. Stage files selectively per logical unit:
   ```powershell
   git add <file1> <file2>
   ```
2. Commit using [Conventional Commits](https://www.conventionalcommits.org/)
   format (`<type>(<optional-scope>): <concise summary>`):
   ```powershell
   git commit -m "feat(ui): add island overlay layout"
   ```
3. Repeat until all changes for the task are cleanly committed and `git status`
   shows no unintended leftovers.

### 5. Push the Branch

Push the branch and set upstream tracking:
```powershell
git push -u origin <branch-name>
```

### 6. Open a Pull Request

1. Check if the GitHub CLI (`gh`) is installed and authenticated:
   ```powershell
   gh auth status
   ```
2. **If `gh` is available and authenticated**, create the PR targeting `main`:
   ```powershell
   gh pr create --base main --title "<PR title>" --body "<PR description>"
   ```
   Include in the PR description:
   - **Summary**: What changed and why.
   - **Key Changes**: Bullet list of the main modifications.
   - **Verification**: Tests, builds, or manual checks performed.
3. **If `gh` is not installed or not authenticated**, provide the user with:
   - The direct GitHub PR creation link:
     `https://github.com/<owner>/<repo>/compare/main...<branch-name>?expand=1`
   - A ready-to-paste PR title and description following the format above.

### 7. Report Back

Summarize for the user:
- Branch name created/used
- List of commits (`git log main..HEAD --oneline`)
- Link to the created Pull Request (or compare URL if `gh` is unavailable)
