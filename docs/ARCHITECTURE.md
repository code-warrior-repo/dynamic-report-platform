# Publication model

```mermaid
flowchart TD
  A[OpenAPI sources] --> B[Discovery and diff]
  B --> C[Discovered definitions]
  D[Admin workbench] --> E[Saved draft]
  C --> F[Validate and publish]
  E --> F
  F --> G[Atomic JSON commit]
  G --> H[Published snapshot]
  H --> I[Report catalog and execution]
  G --> J[Revision history and audit]
  J --> F
```

Source refresh never implicitly enables a report or changes a published operation. Draft and published configuration are separately persisted. The synchronization lock serializes state mutations and file writes; network discovery runs outside that lock and confirms source configuration did not change before committing. The published report snapshot is selected once at the beginning of execution; source/group enablement is checked at lookup. In-flight executions are not cancelled on disable. Source settings are separately managed and not versioned with a report.

The platform is intentionally a single-instance application until a repository abstraction and a transactional database replace the file implementation. Publication changes and historical snapshots are stored together. Administrative source configuration controls destinations; browser parameters cannot specify arbitrary report URLs. Keep egress controls at infrastructure level.
