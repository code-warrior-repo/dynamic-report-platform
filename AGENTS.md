# Codex continuation — Dynamic Report Platform V4.24

This is the V4.24 refactored source candidate. Read README.md, CHANGELOG.md, docs/ARCHITECTURE.md and docs/RELEASE-VERIFICATION.md. Do not assume a successful build or working production release.

## Approved constraints
- Java 21, Spring Boot 4.2.0 target, Gradle, npm, Next.js 16.5.1 target, MUI 9.6.0 target, React 19.3.1 target, JavaScript/JSX. Verify all versions actually resolve and are compatible. Escalate a necessary version change rather than silently substituting versions.
- Static export bundled in one executable Java JAR. No production Node server. No Spring Security, Python, TypeScript application source, Thymeleaf, Bootstrap or legacy two-table Oracle migration.
- Existing 13-table Oracle DDL; JSON development mode. Oracle must never create application-managed configuration/log files or fall back to JSON. Technical logs on stdout. Single-instance memory cache, no published metadata TTL; commit persistence before cache mutation.
- Two YAML users and roles, ADMIN and REPORTER, custom session, CSRF, server authorization, real `/login/` and `/access-denied/`. Do not implement SSO or add tables/runtime dependencies without approval.
- Preserve all V4.23 report workflows: discovery from multiple GET/POST OpenAPI sources, configurable source auth, newly discovered reports disabled, group and parameter type management, all six designer tabs, field ordering, checkbox placement, date rules, dependent/hybrid lookup inputs, configured default format, shared preview/portal renderer, draft/publish/disable/rollback, audit and streamed downloads. Preserve centered 80% body, responsive layout, full-width header/footer and navy/indigo/teal theme.

## First tasks in a working development environment
1. Initialize Git and commit this baseline. Use a non-production workspace; never expose/commit corporate secrets.
2. Verify approved dependency versions and peer compatibility. Generate and review `frontend/package-lock.json` with `npm install --package-lock-only`; commit it. Generate and commit the Gradle wrapper for a verified compatible Gradle version. CI must use locked dependencies. Do not fake a lockfile or wrapper.
3. Run `gradle clean check bootJar` (or the verified wrapper). Fix actual compile and JUnit failures; never skip tests to obtain a build. Record results.
4. In frontend, install Playwright Chromium and run `npm run test:e2e` against the actual built JAR. Inspect browser console, login, all six designer tabs, actual responsive UI, admin modules, report downloads. Expand UI regression cases beyond the current 5 tests.
5. Finish service/DTO/frontend decomposition where it improves actual boundaries; preserve transaction integrity. Review the custom authentication, route authorization, CSP, outbound credentials, validation, error contracts and concurrency. Do not silently introduce libraries or make schema changes. Make normal engineering decisions without requesting routine approval.
6. Use an approved non-production Oracle database to execute the existing DDL and test transactional rollback, restart, persistence and read-only deployment-directory behavior. Verify no local persistent writes. Check operations, retention, security, backup/restore, dependency vulnerabilities and load.
7. Deliver reviewable Git changes and a report distinguishing passed, failed and unexecuted checks. Do not claim production-ready until the agreed release gates pass.

The user expects implementation and test execution, not another architecture-only recommendation. If a build blocker exists, diagnose it and report concrete evidence. Preserve the source candidate and do not discard tests.
