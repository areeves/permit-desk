# Domain model

```mermaid
erDiagram
  accTitle: permit-desk database tables
  accDescr: A user owns applications. An application may have a venue, and has attachments, reviews, history entries, draft suggestions, certificate checks and at most one copy of its reviewed details. A department performs reviews and has reviewers.
  APP_USER ||--o{ APPLICATION : owns
  VENUE |o--o{ APPLICATION : hosts
  APPLICATION ||--o{ ATTACHMENT : has
  APPLICATION ||--o{ REVIEW : requires
  DEPARTMENT ||--o{ REVIEW : performs
  DEPARTMENT |o--o{ APP_USER : employs
  APPLICATION ||--o{ HISTORY_ENTRY : records
  APPLICATION ||--o{ DRAFT_SUGGESTION : receives
  APPLICATION ||--o{ CERTIFICATE_CHECK : receives
  APPLICATION ||--o| REVIEWED_DETAILS : remembers
```

- **A permit** is not a table. Issuing sets the application's status to `ISSUED` and adds a history entry.
- **History entries** are append-only. Each records its actor type: `PERSON`, `SYSTEM` or `AI`. Under [decision 0003](decisions/0003-ai-suggests-people-decide.md), `AI` never causes a state change.
- **Venues** are a fixed list, so a clash is the same venue with overlapping setup-to-teardown times. No geospatial work yet.
- **Reviewed details** are what an application said when changes were last requested. A resubmission is compared with them.
- **Draft suggestions** keep what the model proposed and what the applicant accepted, with the model and prompt version.
- **Certificate checks** keep the values the model read. Flags are worked out each time they are shown, not stored.
