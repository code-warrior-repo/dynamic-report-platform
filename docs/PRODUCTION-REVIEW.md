# Production readiness review — 2.1.0 release candidate

This is a hardening revision of V2, not a certified production release.

## Corrected findings
- Published output format allowlist was ignored; now used in the effective definition. Regression test added.
- Execution and dependent lookups previously read independently changing registry state. A single captured state now supplies the published definition, sources and cache version for each request. In-flight requests may complete after disable; new requests are denied.
- Read-only lookup dependencies now use their configured values, not browser-supplied values.
- Upstream response bodies have a best-effort close deadline, bounded reads and an early declared-size check. Streaming still can fail after response headers are sent. Async download workers and queue are bounded.
- Production profile requires distinct strong credentials, HTTPS upstreams, explicitly allowed origins, secure session cookies, and disables mock controllers. Credential environment references must have REPORT_SOURCE_ prefix. CSP and no-store download headers added. Demo profile is not safe for deployment.
- Invalid top-level schemas and GET request bodies fail discovery instead of being silently treated as valid forms. Some valid OpenAPI specifications are therefore rejected. A required empty body is rejected (a conservative policy, not full schema semantics).
- Audit history capped at 10,000 entries and revision history at 100 per report to limit file growth; export to a durable external audit store is required for compliance.

## Deploy only after gates pass
1. Use JDK 21 and Gradle 8.14.3. Run `gradle clean build` and review test results. Run the packaged application and manually verify login, admin CRUD, refresh, draft/publish, lookup, GET/POST, rollback, restart and disable. Test against actual upstream OpenAPI and files.
2. Run dependency/container vulnerability scans, fix findings, lock dependencies, pin container digests and establish signed build provenance. No scan has been executed here.
3. Configure a TLS reverse proxy, request body/rate/concurrency limits, network egress allowlisting (including DNS resolution), and authentication monitoring. Do not expose the application HTTP port publicly. Origin allowlisting alone is not an SSRF boundary. Scope each upstream credential and use a secret manager. Only trusted administrators may configure sources or import specifications.
4. Use a dedicated data directory, initially empty or containing an approved HTTPS sources.json. Never copy the bundled demo sources into production. Mount it writable by UID 10001 for the container. Use one replica only. Back up the state file, test restoration and monitor filesystem capacity. File persistence is not multi-process transactional storage.
5. Run load and failure tests, verify streaming truncation behavior, timeout handling, and graceful shutdown. Add operational metrics, alerts, centralized logs and external audit retention.

## Remaining release blockers
No Gradle executable or cached Spring dependencies are available in this environment; Maven Central DNS resolution failed. Java parsing is not semantic compilation. Tests are provided but unexecuted. Docker build and browser testing are unverified. The CI workflow must pass before release.

Full OpenAPI 3.0/3.1 semantics (including composite schemas, nested constraint coverage, optional body semantics and all serialization styles), OAuth2 acquisition, per-report RBAC, cross-field rules, bulk operations, external audit, autocomplete, distributed persistence, optimistic admin concurrency, execution rate limiting, credential rotation and migration are not complete. Source refresh still needs a compare-and-approve policy for breaking upstream changes; rollback does not guarantee upstream compatibility. Old source settings are not versioned alongside historical report snapshots. Untrusted regexes and imported schema expansion require additional complexity limits. Bootstrap is loaded from a CDN and should be vendored for controlled deployments. A dedicated production identity provider and security assessment are recommended. No production certification is claimed.
