# AI Disclosure

This project is developed with substantial assistance from AI coding tools. In the interest of
transparency for anyone reading, using, or contributing to this codebase, we disclose how AI is
used in its development.

## Tools used

- **Claude Code** (Anthropic) — the primary AI development environment used for writing and
  refactoring code, authoring documentation and CI/CD automation, running builds and tests, and
  managing the Git/GitHub workflow.
- **MCP servers** connected to Claude Code for reference lookups during development:
  `mcmodding`, `minecraft-dev`, and `neoforge-devdoc` (NeoForge API/mapping/documentation lookups),
  plus `context7` for general library/tool documentation.
- **Claude Code plugins/skills** shaping the workflow: `superpowers` (structured debugging and
  planning discipline), `minecraft-mod-dev` (NeoForge conventions), and the `gh` CLI for PR
  automation. Verification is headless: Gradle builds, `runData`, and the in-world gametest
  server (`runGameTestServer`).

## What AI generated

- The initial clean mod scaffold (renaming the NeoForge MDK, removing example code, and all
  boilerplate classes) was AI-generated.
- The MkDocs documentation site, README, CHANGELOG, and AI disclosure text are AI-written.
- GitHub Actions workflows (build, release, docs deployment) are AI-authored.
- Feature code written during development is predominantly AI-generated under the maintainer's
  direction — including the in-world gametest suite, benchmark/audit instrumentation, and the
  measurement reports in `docs/`.

## Human oversight

The repository maintainer (`skylark193`) reviews AI-generated changes, is accountable for the
project's direction and correctness, and runs builds/checks before changes are merged. Every
change is visible in the public Git history; nothing AI-assisted is hidden.

AI-generated code is not a guarantee of correctness or security. Reported issues will be triaged
and fixed like any other bug, regardless of how the code was written.

## Maintenance of this disclosure

This file is kept up to date as the AI tooling used in this project changes.

*Last updated: 2027-01-04*
