# Dynamic Report Platform V4
Next.js static export, MUI, JavaScript/JSX, Java 21, Spring Boot and Gradle. Single executable JAR. Fresh Oracle 13-table schema only; no legacy migration logic.

## Build
Install Java 21, Gradle 8.14.x, Node 22 and npm. From this directory run `gradle clean bootJar -x test`. First build installs frontend dependencies and generates a package lock; commit that lock for reproducible subsequent builds. Output: `build/libs/dynamic-report-platform-4.0.0.jar`. Node is not needed at runtime. No prebuilt JAR is included.

## Local mock services
Run `java -jar build/libs/dynamic-report-platform-4.0.0.jar` from the project root. Default file mode reads `data/sources.json`. Login admin/admin-demo, open /admin/, API Sources, Refresh sample sources, select a report, edit, save draft and publish. Login reporter/user-demo to use the published report portal. The mock endpoints and example OpenAPI specifications are included in Spring Boot. For a frontend-only mock, run `cd frontend`, `npm install`, then `NEXT_PUBLIC_MOCK_API=true npm run dev` (PowerShell: `$env:NEXT_PUBLIC_MOCK_API="true"; npm run dev`). Open localhost:3000/admin/. Mock drafts and published data are stored in browser localStorage, not Oracle. Mock downloads export the submitted request JSON only. Mock refresh/test are simulated; import is not implemented. Do not enable the mock flag in production.

## Oracle deployment
Execute `database/oracle-ddl.sql` in a fresh Oracle 19c+ schema. Set PORTAL_ORACLE_URL, PORTAL_ORACLE_USERNAME, PORTAL_ORACLE_PASSWORD, PORTAL_ALLOWED_ORIGINS, PORTAL_ADMIN_PASSWORD and PORTAL_USER_PASSWORD. Run `java -jar dynamic-report-platform-4.0.0.jar --spring.profiles.active=prod,oracle`. No PORTAL_DATA_DIR required. No application-managed local file persistence in Oracle mode; technical logging is stdout. JVM/container temporary files may still occur. Single active instance only. Use HTTPS reverse proxy and secure cookies.

## UI scope
80% desktop body, full-width header/footer, top report/sub-report/format selectors, optional vertical selector layout remembered in browser, shared dynamic fields, six-tab designer, drag/drop, checkbox placement, default format, date rules, lookup configuration, report/group/type/source management, draft/publish/rollback and audit. Admin configuration is persisted using the existing backend. Native browser download streams through the backend. Global reusable lookup management, true tree catalog, advanced conditional rules, full OpenAPI schema support, MSW, MUI X/dnd-kit/React Hook Form/TanStack integrations and server-backed user layout preferences are not implemented. MUI core components and native drag/drop are used instead. Bulk changes are sequential. Preview uses shared controls but draft field merging is performed in the browser and may differ from server validation. 

## Verification
Dependency retrieval is unavailable in the generation environment. Neither npm install/static export nor Gradle compilation nor Oracle integration has been run. Existing Java tests are retained but not updated for the static frontend and not executed. Do not treat this source package as a verified runnable or production release. Review CSP (inline scripts required by current static export), run manual UI and security acceptance tests, verify fresh Oracle schema and no application-managed filesystem writes. 
