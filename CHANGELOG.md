# Changelog

## 4.24.0 — Source candidate (unverified full build)

Based on delivered V4.23. No new framework or dependency versions, no new runtime or test packages, no DDL change. No Spring Security, Python or TypeScript application files added.

- Replaced combined PortalController with focused controllers and moved Java source into controller, service, repository, entity, dto, domain, config, auth, client, mapper, validation and exception packages. Updated Spring entity/repository scanning and moved tests into unit/integration packages.
- Extracted domain-facing persistence interfaces and profile-selected file/Oracle adapters. Removed file path and concrete Oracle persistence handling from Registry, ParameterTypes and OperationalEvents. Preserved the existing 13-table row sync/transaction and post-commit cache update.
- Extracted source/report/schema validation; added explicit login and session DTOs and a parameter definition domain record. Added typed persistence conflict and upstream errors and a request correlation filter. Technical log pattern includes the request correlation ID; graceful shutdown configured.
- Added origin verification in the outbound client before credential attachment. Preserved the explicit unauthenticated specification URL use case.
- Retained the dedicated login and access-denied routes, role-aware shell and shared renderer. Separated Next.js route entrypoints, feature modules, services, mocks and layout. Extracted six designer tabs; added in-flight mutation guard and dirty document unload warning.
- Updated JUnit tests for the new architecture and added profile-selection, failure isolation and outbound destination tests. Existing Node routing tests and packaged-JAR Playwright suite retained.
- Gradle now requires an npm lockfile and uses `npm ci` (no implicit install fallback). The lockfile and Gradle wrapper are not generated because dependencies and Gradle are unavailable here.
- Added architecture documentation, honest verification report and Codex handoff instructions.

See docs/RELEASE-VERIFICATION.md before attempting a release. No compiled JAR is supplied. Full compilation, JUnit, static export, Playwright and live Oracle remain unverified. The registry coordinator, report DTOs, admin submodules, renderer decomposition, security review and operational acceptance require further work.
