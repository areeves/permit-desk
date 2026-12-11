# Application workflow

```mermaid
stateDiagram-v2
  [*] --> Draft
  Draft --> Submitted: submit
  Submitted --> InReview: coordinator confirms routing
  Submitted --> ChangesRequested: coordinator returns it
  InReview --> ChangesRequested: reviewer asks for changes
  ChangesRequested --> InReview: resubmit after review
  ChangesRequested --> Submitted: resubmit before routing
  InReview --> Approved: all reviews approve
  InReview --> Rejected: any review rejects
  Approved --> Issued: coordinator issues permit
  Draft --> Withdrawn
  Submitted --> Withdrawn
  InReview --> Withdrawn
  ChangesRequested --> Withdrawn
  Approved --> Withdrawn
```

- Transitions live in one Java class and are rejected if not listed.
- Every transition writes a history entry in the same transaction.
- If a resubmission changes the venue, dates or routing answers, routing is recalculated and affected approvals reset.
- Updates use optimistic locking so two people cannot overwrite each other.
