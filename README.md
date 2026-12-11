# Dynamic Report Platform V3.3 — hybrid Oracle persistence

Java 21, Spring Boot 3.5.8, Gradle, Thymeleaf/Bootstrap. This revision preserves V3.2's UI, six-tab report designer, rules, checkbox placement, default format selection and publication semantics. It changes the Oracle storage adapter and adds operational events. This is **source code**, not a compiled JAR or a production-certified release.

## Run with local JSON (default)

Install JDK 21 and Gradle 8.14.x. From the project root:

```sh
gradle clean bootJar -x test
gradle bootRun
```

Open http://localhost:8080/admin (admin/admin-demo) or http://localhost:8080/ (reporter/user-demo). In API Sources, refresh the sample sources, then configure and publish reports. New reports are disabled by default. You can instead copy `demo/seed-data` to a writable directory and set `PORTAL_DATA_DIR` to that directory. Do not use demo credentials or mock sources in production. The Gradle wrapper binary is not bundled; generate it with `gradle wrapper --gradle-version 8.14.3` if needed.

The browser-only mock is unchanged from V3.2. Run `python -m http.server 8090 --directory demo` and open http://localhost:8090/admin-demo.html. It uses localStorage and synthetic reports, not Oracle or Spring. Historical screenshots show earlier UI revisions.

File mode stores `platform-state.json`, `parameter-types.json`, and append-only `execution-log.jsonl` and `sync-log.jsonl` under `PORTAL_DATA_DIR` (default `./data`). `sources.json` is a first-start file-mode seed. Back up the whole directory. In file-mode production, use an external durable directory, not the deployment directory.

## Run with Oracle 19c+

Use an application schema with appropriate DDL privileges for installation and DML privileges for runtime. Execute `database/oracle-ddl.sql` **once** as schema owner before starting the JAR. It creates thirteen new tables and initializes two metadata rows. Hibernate validates the schema; it does not create or update it. The DDL is intentionally not idempotent. On a partial DDL failure, review the schema and repair before starting. Never run it repeatedly against production.

```sh
export PORTAL_ORACLE_URL='jdbc:oracle:thin:@//dbhost:1521/REPORTPDB'
export PORTAL_ORACLE_USERNAME='REPORT_PORTAL'
# Inject PORTAL_ORACLE_PASSWORD through your deployment secret manager.
java -jar build/libs/dynamic-report-platform-3.3.0.jar --spring.profiles.active=oracle
```

For a deployed JAR, use its actual installed path and `--spring.profiles.active=prod,oracle`. Set `PORTAL_ALLOWED_ORIGINS`, `PORTAL_ADMIN_PASSWORD`, `PORTAL_USER_PASSWORD`, and any `REPORT_SOURCE_...` credential variables. Production disables mock endpoints, enforces HTTPS upstream origins and requires distinct strong passwords. Use a trusted HTTPS reverse proxy. No `PORTAL_DATA_DIR` is required in Oracle mode; a value supplied by the deployment environment is ignored for application-managed persistence. Do not configure `logging.file.name` or `logging.file.path` if stdout-only logging is desired. Database credentials, bootstrap settings and external credentials remain deployment secrets, not DB payloads.

Oracle starts empty on a fresh schema. Add real sources through the admin UI. The app does not import bundled demo data or read `./data/sources.json` in Oracle mode. For a database that already has state, startup restores that state without refreshing upstream specifications.

## Upgrade from V3.2 Oracle

Stop the old application and take an Oracle backup. Run the new DDL in the same schema; it deliberately does not delete or rename the two old tables (`RP_PLATFORM_STATE`, `RP_PARAMETER_TYPES`). For the first V3.3 startup only, set `PORTAL_ORACLE_MIGRATE_V32=true`. The startup transaction, before loading the parameter types and report registry, splits the legacy `CURRENT` documents into new rows and preserves their state and history. A missing old parameter-types document is allowed; a missing legacy platform state or an initialized destination aborts migration. It does not read a disk file and does not overwrite initialized V3.3 data.

Remove the migration flag after successful startup. Use `database/oracle-queries.sql` and compare sources, drafts, published report count, configuration history, types and audit history to the old application before enabling user traffic. The migration path is implemented but **has not been executed against Oracle here**. Do not drop legacy tables until the migration is verified and a rollback plan is accepted. Rolling back to V3.2 after new writes would lose those V3.3 changes unless migrated separately. Existing *file-mode* JSON-to-Oracle import is not automatic; the migration option is specifically for the old Oracle tables.

## Persistence behavior

See `docs/ORACLE-PERSISTENCE.md` for table mapping, design constraints and the deployment acceptance procedure. `OracleDocuments` is a transaction-backed adapter using JPA EntityManager; the entity/repository interfaces are also included for future SQL-oriented services. It compares old/new logical rows and changes only affected rows, not an entire platform CLOB. The existing in-memory Store remains the public catalog's consistency boundary. A metadata row lock and revision check reject stale writes. Publication changes (draft/version/published/audit) are committed before in-memory state is replaced. There is no report-definition TTL.

This remains a **single-active-instance** design. Database locking prevents a stale configuration update but does not broadcast cache changes to another running instance. A clustered cache/event design is still needed for multiple application replicas. Audit retention is inherited (10,000 entries and 100 revisions per report); operational log rows have no automatic retention in this release and require a DBA retention policy.

Technical logs go to stdout. Operational records include target, user, status, format, duration, timestamp, bytes, and correlation ID, not report parameters, API credentials or downloaded content. Report downloads are streamed. The operational logger is best-effort: on failure it emits a technical error to stdout and never falls back to local files in Oracle mode. The current UI retains its administrative audit screen; execution and sync history are accessible by SQL, not new UI screens. A stream rejected before it starts may not create a completion record.

## UI and report workflow

- Report Management: search, status filter, bulk publish saved drafts or disable. Bulk actions remain sequential.
- Designer: General / Fields / Groups / Formats / Rules / Preview. Enabled switch restores a previously approved version; Save Draft does not alter the published catalog. Publish validates and replaces the snapshot. Group/field ordering, parameter control aliases, visual lookup configuration, checkbox position (LEFT default, RIGHT, ABOVE, BELOW), and single default output format are preserved.
- Preview and Report Portal share the same form renderer. Date range presets and cross-field date validation, select-or-text controls, enum restrictions, dependent lookups and grouped sorting checkboxes are preserved. The user selects a download format from a dropdown, initially the configured default.
- Parameter Types: managed aliases of approved renderers; referenced types cannot be deleted or have their renderer changed. No arbitrary code injection.
- API Sources: source CRUD, import, refresh and connectivity check. Report Groups: hierarchy and enable/disable. History/rollback and audit are retained.

## Verification status

Java 21 syntax parsing and JavaScript syntax checks were performed, along with DDL/entity mapping and ZIP integrity checks. No semantic Gradle compilation or JUnit run was performed: Gradle and Spring dependencies were unavailable, and DNS for dependency repositories failed. Oracle DDL, JPA mapping/schema validation, migration, live persistence, actual file-system isolation and Spring runtime remain unverified. This release must pass the deployment checklist before production use. It retains inherited V3.2 limitations, including partial OpenAPI support, no global lookup-management UI, no multi-instance cache synchronization, no report-level RBAC, no SSO and no automated deployment acceptance tests.
