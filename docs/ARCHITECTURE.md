# V4.24 architecture

## Deployment

The application is a modular monolith: Next.js App Router static export (JavaScript/JSX, MUI) is served from the executable Spring Boot JAR. Same-origin REST APIs use the existing custom session authentication. Node is needed at build time only. Oracle and JSON use the same business service interfaces. Oracle mode selects no file repository. Browser layout preference remains localStorage; technical logs use stdout. The existing 13-table DDL is unchanged.

## Backend packages

- `controller`: separate HTTP controllers for login/session, pages, source discovery, report catalog/configuration, publication, execution, lookup, report groups, parameter definitions, audit and mock endpoints.
- `service/report`: synchronized Registry coordinator, catalog/draft/publication orchestration and the current immutable-by-convention state reference. A single coordinator preserves the existing atomic publication semantics. This is not yet a complete decomposition into independent domain services.
- `service/execution`, `service/parameter`, `service/audit`: execution and lookup work, type registry and operational events.
- `repository`: domain-facing `ReportStateRepository`, `ParameterDefinitionRepository` and `OperationalEventRepository`. No filesystem or Oracle adapter imports in the three persistence-using services.
- `repository/file`: atomic JSON replacement and append-only operational JSONL.
- `repository/oracle/adapter`: domain adapter delegates to transactional OracleDocuments for row-level synchronization. The in-memory state advances only after database transaction returns. `repository/oracle/jpa` contains the 13 Spring Data repository interfaces.
- `entity/oracle`: JPA entities and shared mapped superclass, scanned explicitly by OracleConfig.
- `domain`: report, publication and parameter definitions. Most existing report API records remain shared domain/wire objects; a comprehensive DTO separation remains outstanding.
- `dto/request`, `dto/response`: explicit login, preview lookup and session contracts. Wire field names preserved.
- `validation`: source configuration, report configuration, date rules and shared schema value validation.
- `client`, `mapper`, `auth`, `exception`, `config`: outbound HTTP, OpenAPI parsing, custom authentication, error mapping, correlation and runtime configuration.

### Persistence boundary

Services inject repository interfaces. Spring profile `!oracle` activates FilePortalRepository; profile `oracle` activates OraclePortalRepository and OracleDocuments. Missing Oracle beans fail startup rather than selecting file persistence. In Oracle mode the adapter retains its last committed revision/payload for optimistic conflict detection; OracleDocuments keeps the row synchronization and revision lock in one transaction. Registry serializes changes and replaces the in-memory state after repository success. Operational log failures are logged on stdout and do not fall back to files. Single active instance only; cross-instance cache/session coordination is not implemented.

### REST compatibility

Existing API paths and success payload fields are preserved. Domain validation errors use 400; database conflicts 409; persistence access errors 503; upstream protocol errors 502; upstream timeouts 504; unexpected errors 500. `X-Correlation-ID` is generated server-side and added to request logs and centralized errors. Authentication responses continue to use the existing custom error contract. More comprehensive error typing, request DTOs and API versioning are future work.

## Frontend

`app` contains static route entrypoints for `/`, `/admin/`, `/login/` and `/access-denied/`. `features` contains portal, administration, authentication and report designer implementations. Six designer tabs are separate components in `features/report-designer/tabs`. Shared rendering is in `renderers/Fields.jsx`; navigation and theme in `components/layout` and `theme`; same-origin calls in `services/apiClient.js`; mock adapter and fixtures in `mocks`. Designer uses shared controls, blocks duplicate saves/publishes and warns on document unload when dirty. The administration feature and renderer are still consolidated modules; full feature-by-feature and field-by-field decomposition and visual regression coverage are remaining work.

## Security and operations

No Spring Security. Custom authentication retains YAML users/roles, PBKDF2 hashes, cookie-only session tracking, CSRF, session rotation and path-based authorization. Outbound HTTP checks configured destination origin before attaching credentials. Existing CSP allows inline hydration scripts; tighten and validate in the actual browser. Configure production HTTPS and rate limiting. Graceful shutdown and correlation IDs are configured. Production readiness still requires live dependency resolution, complete build, browser testing, Oracle tests, independent security review, reproducible lockfiles and operational acceptance.
