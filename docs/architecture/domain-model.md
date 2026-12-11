# Domain model

```mermaid
erDiagram
  USER ||--o{ APPLICATION : submits
  VENUE ||--o{ APPLICATION : hosts
  APPLICATION ||--o{ ATTACHMENT : has
  APPLICATION ||--o{ REVIEW : requires
  DEPARTMENT ||--o{ REVIEW : performs
  DEPARTMENT ||--o{ USER : employs
  APPLICATION ||--o{ HISTORY_ENTRY : records
  APPLICATION |o--o| PERMIT : yields
  ATTACHMENT ||--o{ FINDING : raises
```

- **History entries** are append-only. They drive the audit view and later reporting.
- **Venues** are a fixed list in the MVP, so a clash is the same venue with overlapping setup-to-teardown times. No geospatial work yet.
- **Findings** are problems detected in an attachment, with their source (rule or AI).
