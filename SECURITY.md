# Security Policy

## Supported versions

Security fixes ship on the latest release line of Lava Infused Redux (the current
minor on the MC/NeoForge version shown in [README](README.md)). Older releases get
fixes at maintainer discretion.

## Reporting a vulnerability

Please report vulnerabilities **privately**, not in a public issue:

- GitHub → Security tab → *Report a vulnerability* (private advisory), or
- open a private contact via the maintainer's GitHub profile.

Include the mod version, Minecraft/NeoForge versions, and how to reproduce. We aim
to acknowledge within a week; fixes ship as a patch release with a security note.

## Scope notes

- Container/menu interactions follow vanilla's server-side validation; FE handlers
  bound every insert/extract by config-driven limits and range-checked data
  components.
- The mod's config/history files (`config/lava_infused_redux/*`) are yours to edit;
  malformed lines are skipped with a warning rather than crashing boot — if a file
  you control can still crash or misbehave, that is worth reporting.
