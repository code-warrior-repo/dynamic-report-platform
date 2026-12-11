# V3.1 update — date ranges, hybrid inputs, Oracle profile

## Oracle (optional, Oracle 19c or later)
Default startup still uses JSON and memory; JPA and datasource auto-configuration are excluded from the main application. The `oracle` profile explicitly enables the datasource, JPA entity manager, repositories and transactions. No annotation changes are required. Run `database/oracle-ddl.sql` as your application schema owner before startup. Hibernate validates the schema, not creates it.

```bash
export PORTAL_ORACLE_URL='jdbc:oracle:thin:@//dbhost:1521/REPORTPDB'
export PORTAL_ORACLE_USERNAME='REPORT_PORTAL'
export PORTAL_ORACLE_PASSWORD='your-secret'
gradle bootRun --args='--spring.profiles.active=oracle'
```

For production combine `prod,oracle` and supply the production secrets/origin variables described below. Oracle profile starts with an empty catalog when no database state exists; it does not automatically import local JSON. To migrate offline, stop the application and insert the existing JSON documents into the two tables as CLOBs using bound parameters (DOC_ID `CURRENT`, ROW_VERSION `0`). State is `platform-state.json`; types are `parameter-types.json` if present. Back up both tables together. Do not overwrite a populated database without a migration plan.

`RP_PLATFORM_STATE` stores the entire source/catalog/draft/published/history/group/audit document in a versioned CLOB row. `RP_PARAMETER_TYPES` stores reusable type definitions in a separate versioned CLOB row. This intentionally preserves the single-snapshot publication semantics instead of introducing partially normalized writes. JPA repositories and entities are in `com.reportportal.oracle`. The in-memory registry is updated only after the DB transaction returns successfully. The database adapter checks expected prior payload and uses JPA optimistic locking. Single running application instance only; this is not a distributed cache. A fully normalized relational schema and automatic migration are not included.

## New report controls
Rules tab: select two OpenAPI date parameters; configure inclusive maximum days, same-day/future allowance, paired requirement, quick presets and relative default days. Relative defaults are computed in the shared browser renderer at form opening; the backend validates submitted values using `PORTAL_BUSINESS_ZONE` (default America/New_York). Rules are saved with drafts and published snapshots. The original date parameters remain independent on the wire. Date-only fields, not date-time ranges, are supported. Generic number/conditional rules are not included in this update.

Field types: COMBOBOX, SELECT_OR_TEXT, MULTI_COMBOBOX, TAGS and TEXT_LIST. Hybrid controls allow manual string values even when a lookup is configured; API enum/pattern/type validation still applies on execution. TAGS and TEXT_LIST use a multiline input, not removable chips. Search is local filtering of returned options, not server-side autocomplete. The demo's order report includes a customer lookup and a configured date range. The actual seed starts disabled; publish it in the designer.

Layout: 80% centered desktop body including sidebar, full-width header/footer, 95% below 1367px and 100% on mobile. The six-tab designer and publication actions are retained.

Verification: Java source syntax parsing, JavaScript syntax check, Chromium mock Rules/Preview rendering and Last 7 days preset, and ZIP/JSON checks. At 1600px the body measured 1280px. Gradle compilation, live Spring integration, Oracle schema/driver tests and JUnit have not run. Screenshots are from browser mock, not a running Spring server. No production-readiness certification.

---

# Dynamic Report Platform V3.1 — Report Management & Publication

Java 21 / Spring Boot 3.5.8 / Gradle / Thymeleaf / Bootstrap 5 / native JavaScript. JSON storage and in-memory published snapshots. Based on the V2.1 code, with a redesigned frontend and persistent parameter-type management. This is a source delivery, not a production-certified build.

## Preview immediately (no Java or Gradle)

Open `demo/admin-demo.html` in a normal browser. The HTML is self-contained and uses the same template, CSS and JavaScript as the application, plus a browser-local mock API adapter. One order report is already published so the enabled switch and portal can be explored; the customer report starts disabled. The mock adapter is illustrative, not a substitute for backend validation or actual source discovery. For shared storage across the admin and report portal pages, serve the demo folder over HTTP:

```sh
cd demo
python -m http.server 8090
```

Open http://localhost:8090/admin-demo.html. The Report Portal link opens `index-demo.html`. Data is stored in the browser's localStorage when available. Clear the site storage to reset. The mock report download is synthetic. Screenshots in `demo/screenshots/` were captured from this mock UI in Chromium, not from a running Spring server.

## Run Spring Boot

Use a fresh directory, JDK 21 and Gradle 8.14.x:

```sh
gradle clean bootJar -x test
gradle bootRun
```

Gradle wrapper binaries are not included. Generate with `gradle wrapper --gradle-version 8.14.3` if desired. Browse http://localhost:8080/admin (admin/admin-demo), or http://localhost:8080/ (reporter/user-demo). Do not deploy demo credentials.

The standard data directory starts without discovered reports. Navigate to API Sources and refresh Orders and Customers, then Report Management / Design. New reports are disabled. Alternatively, to see preconfigured groups and dependent lookups without manually entering them, run with the included seed directory (all reports remain disabled until published):

```sh
PORTAL_DATA_DIR=./demo/seed-data gradle bootRun
```

PowerShell: `$env:PORTAL_DATA_DIR='./demo/seed-data'; gradle bootRun`.

Seed is mutable; copy it to a new directory before reuse. Do not use it in production. Sources use localhost:8080; keep the default port or update URLs and allowlist.

## Main workflow

- Report Management: search, status filter, select rows, bulk publish saved drafts or disable; click Design.
- Designer: six tabs General / Fields / Groups / Formats / Rules / Preview. Status switch at top; two-pane field list and property inspector. Drag fields or use arrows. Configure a field's label, mandatory/visible flags, compatible control, group, fixed/default JSON value, and visual lookup mapping. API-required fields cannot be relaxed. Set group order 90 to place Order By at the end. Formats are restricted to API-declared media types.
- Preview: uses the same renderForm/makeField code as the report portal. Preview lookup endpoint is administrator-only; no report execution. Browser validation only, not a full server validation dry run.
- Save Draft does not update the published snapshot. Publish saves the current draft, then validates and publishes it. Disable removes the published report; the top switch restores the last approved revision, not the unsaved draft. First publication requires the Publish action. History and restore are in General.
- Parameter Types: create custom aliases using supported renderers; edit display name and availability; delete unused custom aliases. Referenced types cannot be deleted or have their renderer changed. The backend resolves alias IDs to actual renderer IDs at publication. Schema compatibility is enforced by existing handler strategies. No arbitrary executable renderer code is accepted.
- Report Groups: create/edit/delete catalog groups with parent ID, label, order, enabled status. Parent disable restricts published access. API Sources: configure auth, test, import JSON, refresh, review differences. Audit Log: recent administrative actions.
- Report Portal: searchable grouped catalog, common form renderer, enum and lookup controls, native download. Mock GET Orders and POST Customers APIs return synthetic CSV/JSON. The real backend streams external responses.

## Persistence

`platform-state.json` holds discovered reports, drafts, published snapshots, groups, history and audit. `parameter-types.json` stores managed type definitions. Writes use atomic file replacement; published snapshots are independent of drafts. No report-definition TTL. The deployment is single-instance. Back up both files before upgrades. A source refresh does not automatically publish changes. Source/group disabling affects catalog access immediately. Requests already in flight may finish.

## Verification and scope

Java main-source syntax parsed successfully; JavaScript passed `node --check`; Chromium mock UI smoke check opened all five tabs, edited a label, saved draft, published, opened parameter types and report management and rendered the report portal without uncaught page errors. JUnit execution intentionally deferred per request. Gradle compilation, Spring runtime integration, actual upstream downloads and backend persistence were not verified here (Gradle/dependencies unavailable). Browser screenshots confirm layout, not backend correctness.

The five-tab designer, sidebar, theme, field inspector and core management/publication flows are implemented. Remaining differences from the broader V3 proposal: no separate global reusable lookup manager or validation manager, no report execution history, no configurable format labels/default/filename pattern, no collapsible group settings, no visual draft/published diff, no full tree drag/drop for catalog groups, no pagination, no custom validator/schema property editor for types, no cross-field rules, no SSO/report-level RBAC. The catalog groups appear as grouped paths rather than a fully nested tree. Bulk publication is sequential, not atomic across selected reports. The mock adapter does not implement live source import/refresh or all backend rules. Existing OpenAPI mapper covers common 3.x GET/POST and local references, not all OpenAPI schemas. The Java packages remain based on V2.1. Production hardening and JUnit/CI verification are deferred, not certified.

See historical V2.1 review in docs/PRODUCTION-REVIEW.md for inherited operational settings. Production profile disables mock APIs and requires HTTPS origins and distinct strong passwords. Never use the browser mock as an authentication or security test.

## V3.2 update
- Formats tab has a single default radio choice among enabled MIME types. Preview and the user dropdown select that value initially; disabling it chooses another enabled format. Older configurations fall back to first available format. Published snapshots retain their own default.
- Checkbox position is configurable per field: LEFT (default), RIGHT, ABOVE, BELOW. Applies to individual checkboxes and option groups.
- Oracle mode initializes without a local data directory, persists source definitions, raw refreshed specifications, drafts, published snapshots, versions, groups and administrative audit in RP_PLATFORM_STATE; parameter types in RP_PARAMETER_TYPES. Technical logs use stdout. No local fallback. Existing JSON is not automatically migrated. Separate execution/synchronization log tables and normalized relational schema are not implemented.
- Verification: JavaScript syntax and archive checks only; Java compilation, live database and browser interactions not verified for this revision. Existing V3.1 screenshots are historical.
