# Oracle V3.3 persistence design and acceptance

## Storage mapping

All thirteen tables contain a SHA-256 key (`DOC_ID`), readable `LOGICAL_KEY`, JSON CLOB `PAYLOAD`, optimistic `ROW_VERSION` and timestamp `UPDATED_AT`. Where useful, indexed virtual columns extract relational keys or flags from JSON. This is a **hybrid per-record document model**, not fully normalized relational entities with foreign keys. History intentionally retains report/source identities even after rediscovery removes a report. Domain integrity remains enforced by the registry. The `RP_REPORT_PUBLISHED` payload is the immutable effective snapshot, rather than a foreign-key pointer to a revision; it is persisted in the same transaction as history.

| Table | Row granularity and purpose |
| --- | --- |
| RP_API_SOURCE | One row per API source |
| RP_API_SPECIFICATION | One row per source's latest raw OpenAPI document |
| RP_REPORT_GROUP | One row per catalog group |
| RP_REPORT | One row per discovered report |
| RP_REPORT_DRAFT | One row per saved draft |
| RP_REPORT_VERSION | One row per report revision |
| RP_REPORT_PUBLISHED | One row per active published snapshot |
| RP_PARAMETER_TYPE | One row per saved parameter type definition |
| RP_LOOKUP_CONFIG | One row per draft field lookup (SQL-readable projection; authoritative lookup remains inline in draft and snapshot) |
| RP_APP_CONFIG | Two metadata rows for state and type revisions; reserved for future app settings. No global settings UI. |
| RP_AUDIT_LOG | One row per retained administrative registry event |
| RP_EXECUTION_LOG | One row per recorded report execution completion/failure |
| RP_SYNC_LOG | One row per recorded source refresh/import attempt |

Source credentials are referenced by environment variable name only. App-managed config and audit paths use DB before any filesystem path. Technical diagnostics use stdout. No fallback to files if the DB is unavailable. Framework/JVM temporary directories are separate; this is not a claim that the JVM never touches disk. Avoid setting a deployment-local JVM temp directory.

## Atomicity and cache

On startup the adapter locks the state metadata while reconstructing the existing Store. Mutations compare the caller's prior revision to the locked database revision, diff logical rows against the prior snapshot, update/delete only changed rows, and update the metadata revision. Transaction failure leaves the registry's cached state unchanged. The type repository uses its own metadata lock and compares the prior type document logically (not array order). Within one process, Registry serializes report and type mutations. No cross-instance cache refresh is implemented.

The existing file-mode atomic JSON operations remain intact. Operational logs are independent of the report state transaction and do not invalidate the report metadata cache. They are deliberately best-effort, with persistence failures visible on stdout. Successful streaming means the server wrote the response; it is not a guarantee that the browser saved the file. The inherited execution/audit scope does not record every authentication failure or all validation errors occurring before MVC binding. Direct report payloads are never written to the application's persistence layer.

## Migration

See the README's upgrade procedure. The opt-in migration reads only V3.2 Oracle `CURRENT` rows. All new row writes and metadata updates are in a single Spring transaction. Legacy rows remain untouched. A failed migration must be investigated; do not reset metadata or truncate tables without a backup. File-to-DB migration is not part of this release.

## Required acceptance procedure (not executed here)

- Build the JAR using JDK 21 and Gradle (`gradle clean bootJar -x test`).
- Execute the DDL against an Oracle 19c test schema; run with `oracle` and confirm Hibernate validates mappings.
- If upgrading, test migration with a copied schema and compare all legacy records to the new per-domain rows. Remove migration flag before restart.
- Launch from an empty working directory with `PORTAL_DATA_DIR` deliberately pointing at an unavailable path; run the process as a non-root user with no write permission in the deployment directory. Keep the JAR readable and the OS temporary directory writable.
- Add source, refresh, import, edit draft, change checkbox alignment and default format, save type, change group, publish and execute GET and POST reports. Exercise disable/re-enable and rollback. Verify published settings do not change on draft save.
- Check that no deployment-local `data` directory, JSON, JSONL, audit, or report file is created. Check `oracle-queries.sql` results and operational event rows, including a failed sync and failed download. If needed, use OS-level tracing to distinguish framework temp files from persistent writes.
- Stop app, replace JAR, delete deployment directory, and start again. Verify report configuration, history, sources, default formats, types and publication status are restored without contacting the upstream OpenAPI endpoints.
- Simulate DB outage at startup: startup must fail, with no file fallback. Simulate DB write outage during publish: previous cache must remain visible and operation must fail. Simulate log insert failure: stdout must record the failure, not a local JSONL file.
- For production, review log retention, Oracle backups, security settings, actual external specs, database grants, capacity and dependency vulnerabilities. Keep only one active app instance until distributed invalidation is implemented.
