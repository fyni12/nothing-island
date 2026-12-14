---
name: roadmap-tracker
description: >-
  Keeps the project's architecture and milestone log up to date. Use this skill
  whenever completing a milestone, finishing a PR, starting a new phase, or
  making an architectural decision in Nothing Island so that
  docs/ARCHITECTURE_AND_ROADMAP.md always reflects the current state of the
  project.
---

# Roadmap & Architecture Tracker

Whenever you complete a milestone, open a PR, start a new phase, or make a
notable architectural decision in this repository, update
`docs/ARCHITECTURE_AND_ROADMAP.md` before finishing the work.

## When to Update

- Starting or completing a PR/milestone in the roadmap table.
- Adding, changing, or dropping a major technical decision (permissions,
  services, battery optimizations, UI architecture, dependencies).
- Discovering an important platform constraint or trade-off that future work
  should respect.

## How to Update `docs/ARCHITECTURE_AND_ROADMAP.md`

1. **Update the Roadmap Table (Section 3)**:
   - Update the status (`Pendiente` -> `En progreso` -> `Completado`), branch
     name, and PR link/number if available.
2. **Append/Update the Milestone Changelog (Section 4)**:
   - Under the corresponding milestone heading, concisely record what was built,
     key files/modules introduced, and any verification performed.
3. **Update Architecture Decisions (Section 2)** if any design choice evolved
   during implementation.
4. Keep entries concise, factual, and written in Spanish to match the rest of
   the document.
5. Include the `docs/ARCHITECTURE_AND_ROADMAP.md` update in its own clean
   `docs:` commit (or the milestone's final documentation commit) before pushing
   the PR.
