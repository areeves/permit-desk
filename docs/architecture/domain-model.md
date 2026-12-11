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
  APPLICATION |o--o{ AI_SUGGESTION : receives
```

- **History entries** are append-only. They drive the audit view and later reporting. Each records its actor type: `PERSON`, `SYSTEM` or `AI`. Under [decision 0003](decisions/0003-ai-suggests-people-decide.md), `AI` never causes a state change.
- **Venues** are a fixed list in the MVP, so a clash is the same venue with overlapping setup-to-teardown times. No geospatial work yet.
- **Findings** are problems detected in an attachment, with their source (rule or AI).
- **AI suggestions** keep what the model proposed next to what the person finally accepted, per field, with the model and prompt version. Comparing the two shows how often people correct the AI. A suggestion made before a draft is saved is linked to the application when it is saved.
