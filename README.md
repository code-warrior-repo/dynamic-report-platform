# Dynamic Report Platform V4.24
Next.js static export, MUI, JavaScript/JSX, Java 21, Spring Boot and Gradle. Single executable JAR. Fresh Oracle 13-table schema only; no legacy migration logic.

## Build
Install Java 21, Gradle 8.14.x, Node 22 and npm. From this directory run `gradle clean check bootJar`. Before the first build, resolve the pinned frontend dependencies in `frontend` with `npm install --package-lock-only`, review and commit `package-lock.json`, then run Gradle from the project root. Gradle requires the lockfile and uses `npm ci` exclusively. The lockfile is absent in this candidate because registry access was unavailable. Output: `build/libs/dynamic-report-platform-4.24.0.jar`. Node is not needed at runtime. No prebuilt JAR is included.

## Local mock services
Run `java -jar build/libs/dynamic-report-platform-4.24.0.jar` from the project root. Default file mode reads `data/sources.json`. Login admin/admin-demo, open /admin/, API Sources, Refresh sample sources, select a report, edit, save draft and publish. Login reporter/user-demo to use the published report portal. The mock endpoints and example OpenAPI specifications are included in Spring Boot. For a frontend-only mock, run `cd frontend`, `npm install`, then `NEXT_PUBLIC_MOCK_API=true npm run dev` (PowerShell: `$env:NEXT_PUBLIC_MOCK_API="true"; npm run dev`). Open localhost:3000/login/ (or /admin/) and sign in using the same demo accounts. Mock drafts and published data are stored in browser localStorage, not Oracle. Mock downloads export the submitted request JSON only. Mock refresh/test are simulated; import is not implemented. Do not enable the mock flag in production.

## Oracle deployment
Execute `database/oracle-ddl.sql` in a fresh Oracle 19c+ schema. Set PORTAL_ORACLE_URL, PORTAL_ORACLE_USERNAME, PORTAL_ORACLE_PASSWORD, PORTAL_ALLOWED_ORIGINS, PORTAL_ADMIN_PASSWORD_HASH and PORTAL_USER_PASSWORD_HASH. Run `java -jar dynamic-report-platform-4.24.0.jar --spring.profiles.active=prod,oracle`. No PORTAL_DATA_DIR required. No application-managed local file persistence in Oracle mode; technical logging is stdout. JVM/container temporary files may still occur. Single active instance only. Use HTTPS reverse proxy and secure cookies.

## UI scope
80% desktop body, full-width header/footer, top report/sub-report/format selectors, optional vertical selector layout remembered in browser, shared dynamic fields, six-tab designer, drag/drop, checkbox placement, default format, date rules, lookup configuration, report/group/type/source management, draft/publish/rollback and audit. Admin configuration is persisted using the existing backend. Native browser download streams through the backend. Global reusable lookup management, true tree catalog, advanced conditional rules, full OpenAPI schema support, MSW, MUI X/dnd-kit/React Hook Form/TanStack integrations and server-backed user layout preferences are not implemented. MUI core components and native drag/drop are used instead. Bulk changes are sequential. Preview uses shared controls but draft field merging is performed in the browser and may differ from server validation. 

## Verification
Dependency retrieval is unavailable in the generation environment. Neither npm install/static export nor Gradle compilation nor Oracle integration has been run. Three dependency-free JavaScript routing tests and an independent Java password hashing smoke check passed. JUnit, full application compilation and Playwright browser tests have not been executed. Do not treat this source package as a verified runnable or production release. Review CSP (inline scripts required by current static export), run manual UI and security acceptance tests, verify fresh Oracle schema and no application-managed filesystem writes. 

## Framework baseline (unchanged from V4.23)
Spring Boot 4.2.0, Next.js 16.5.1, MUI 9.6.0, React 19.3.1. Spring MVC starter and relocated database auto-configuration classes updated. Jackson 2 compatibility module and explicit HTTP converter preference preserve existing JSON tree models and stored documents; this is a transitional choice, not a Jackson 3 migration. Jackson 2 support is deprecated. Custom local authentication replaces the previous framework login; SSO not included. Gradle 8.14.x remains supported. Exact frontend direct versions are pinned; lockfile and resolved peer compatibility must be verified by npm installation. No Gradle wrapper binaries are provided.

## V4.24 local authentication
Two users and two roles are defined in application.yml. ADMIN has REPORT_VIEW, REPORT_EXECUTE and REPORT_MANAGE (all administration operations); REPORTER has only REPORT_VIEW and REPORT_EXECUTE. The server checks permissions on API requests, independent of the UI. Protected document routes redirect anonymous users to /login/ before serving the page, and the UI guard rechecks the session. Static exported assets contain no private data. Sessions and login throttling are process-local; use HTTPS and an upstream rate limiter. The application rejects known demo passwords in production. Use distinct strong passwords. Generate hashes using the Java utility described below and provide the output in the respective environment variables. Hash format: PBKDF2-HMAC-SHA256, 600000 iterations, random 16-byte salt, 32-byte hash. No user/session database tables. Login and logout require CSRF, as do mutations and downloads. Session ID and CSRF token rotate at login. The production deployment must undergo independent security review, endpoint bypass tests, CSRF/session tests and load tests before use; this is custom authentication, not an equivalent replacement for a mature security framework. No SSO implementation.

## V4.24 Java password utility
No Python is required. The Java generator and the application share the same `PasswordHasher` class. Existing hashes remain valid. In an interactive terminal at the project root, run:

```sh
gradle generatePasswordHash
java -cp build/password-utility com.reportportal.auth.PasswordHashGenerator
```

The Gradle task compiles only the two utility classes and prints the command to execute; the direct Java command preserves access to the terminal for non-echoing password input. Alternatively, use Java 21 directly without Gradle:

```sh
javac -d build/password-utility src/main/java/com/reportportal/auth/PasswordHasher.java src/main/java/com/reportportal/auth/PasswordHashGenerator.java
java -cp build/password-utility com.reportportal.auth.PasswordHashGenerator
```

Run separately for each user. Enter and confirm the password at the hidden prompts. Copy the resulting hash into the appropriate external environment variable. The utility rejects missing terminals and command-line password arguments; it does not write credentials or hashes to files. No new runtime dependency or schema change was made. V4.24 retains the dedicated login and access-denied pages, backend document route protection and development-only Playwright dependency from V4.23. It reorganizes controller, service, repository, entity, DTO, validation and frontend feature packages and adds further regression cases. The application version is 4.24.0; Spring Boot stays at 4.2.0.

## V4.24 release verification

V4.24 is a candidate, not an approved production release. The login page is now a real static-export route at `/login/`. Anonymous requests to `/` and `/admin/` redirect on the server; a reporter requesting `/admin/` is sent to `/access-denied/`. The browser guard also handles session expiration, safe return URLs and session-check errors. Existing user credentials and role definitions are unchanged.

Run from the repository root:

```sh
gradle clean check bootJar
cd frontend
npx playwright install chromium
npm run test:e2e
```

JUnit and JavaScript unit tests are dependencies of `bootJar`. Browser tests run against the real built JAR on loopback port 18080 with an isolated temporary file-mode data directory, seeded test sources, and demo credentials; they do not use production Oracle or frontend mock mode. CI runs the entire sequence, uploads browser reports, and uploads the JAR only after the tests pass. Playwright is pinned as a development-only dependency. Use `npx playwright install --with-deps chromium` on Linux CI when OS browser dependencies are missing.

See `docs/RELEASE-VERIFICATION.md` for the current test results, known limitations, and production release gates. See `AGENTS.md` for the Codex continuation instructions and `CHANGELOG.md` for the exact scope of this revision.
