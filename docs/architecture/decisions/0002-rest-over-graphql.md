# 0002: REST rather than GraphQL

**Status:** Accepted

**Context:** One first-party client and screens with predictable data needs.

**Decision:** REST. An OpenAPI description and a generated client were planned but not built, so the TypeScript client is written by hand.

**Consequences:** Straightforward authorization and caching. Some screens may need purpose-built endpoints. Revisit if clients or data shapes multiply.
