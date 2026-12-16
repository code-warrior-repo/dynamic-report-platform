# V4.24 verification report

## Actual checks executed in the generation environment

| Check | Result |
|---|---|
| JDK | Java 21 available |
| Node | Node 22 available |
| Java syntax | 78 main/test source files parsed using JDK compiler parser; no syntax diagnostics (not semantic compilation) |
| Java package paths | All package declarations match source directory paths |
| JavaScript/JSX syntax and local imports | 29 source/config/test files parsed; no syntax or missing relative-import errors |
| JS static identifier/local export check | No unresolved local identifiers/exports in selected compiler diagnostics; external package and Node typings unavailable |
| Node tests | 3 passed, 0 failed |
| Java password utility | Both utility classes compiled; round trip, incorrect password rejection, random salt and both bundled demo hashes passed standalone smoke test |
| JSON/YAML | Parsed successfully |
| Oracle DDL | 13 CREATE TABLE declarations; byte-for-byte identical to delivered V4.23 |
| Dependency registry probes | npm registry DNS lookup failed; Maven Central DNS lookup timed out |
| Gradle | Not installed; no usable cached distribution identified |
| ZIP | Tested after packaging |

## Tests written but NOT executed

25 JUnit test methods (includes existing and additional tests). New profile-adapter tests use a Spring annotation context with mocked OracleDocuments, checking Oracle no-file routing, fail-closed absence of adapter, JSON profile selection and failed commit isolation. New outbound-client tests verify explicit configured destinations. Existing login/session, permission, publication, group, OpenAPI and validation cases remain. This is not live Oracle coverage.

Five Playwright scenarios are retained, running against the packaged JAR. They cover login/redirects, permissions, session loss, discovery, draft/publish, default format, validation and real download. All five are unexecuted. They do not cover every designer tab or renderer yet.

## Unexecuted release gates / blockers

- Dependency resolution and frontend peer compatibility; complete Gradle Java compilation, JUnit, Next.js static export, packaged JAR startup and browser execution. Versions remain the previously configured targets, not newly resolved versions.
- Reproducible dependency lockfile and Gradle wrapper. The npm lockfile is deliberately not fabricated. Generate it with approved network access, review/commit it, then run Gradle; V4.24 now requires it and uses npm ci. A clean build without the lockfile intentionally fails. Gradle wrapper must also be generated in a working environment.
- Live Oracle DDL, transaction, restart and filesystem isolation tests; actual read-only deployment directory test. Profile adapters remove file dependencies from business services but runtime behavior remains unverified.
- Security review of custom auth, rate limiting, reverse proxy/HTTPS configuration, CSRF, role enforcement for all endpoints, malformed request and session tests; CSP still permits inline hydration scripts. Dependency vulnerability and license review.
- Full UI/visual regression, accessibility, all report parameter controls and failure states. The six-tab components have been source-refactored, not browser-verified. Preview may still differ in draft merge/validation from backend.
- Further decomposition: Registry remains the synchronized orchestration owner, some API records remain domain records, administration/field renderer remain larger modules. No API versioning, comprehensive typed DTO conversion, server-backed preferences, distributed cache, full operational health/metrics, audit retention redesign, or live performance and recovery certification in this candidate.
- Business operational logging remains best effort. Existing administrative history cap and single-instance cache/session constraints remain. Existing Jackson 2 compatibility module remains, not Jackson 3 migration.

No production JAR included. This archive is suitable as the source baseline for Codex continuation, not production deployment approval. No new dependencies or schema changes made in V4.24.
