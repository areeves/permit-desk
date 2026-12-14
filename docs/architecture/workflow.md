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
- If a resubmission changes the venue, dates or routing answers, routing is recalculated and affected approvals reset. See [Resubmission](#resubmission).
- Updates use optimistic locking so two people cannot overwrite each other.

## Resubmission

A resubmitted application goes back to review, compared with what it said when changes were requested.

| Change | Reviews that start again |
| --- | --- |
| Any | the department that asked for changes |
| Venue, or any of the four times | every department |
| A routing answer | departments whose [routing reasons](../features/review-workflow.md#routing-rules-starting-set) are now different; a newly suggested department joins |

No department is removed by a resubmission. An answer that no rule uses, or that does not cross a threshold, resets nothing.
