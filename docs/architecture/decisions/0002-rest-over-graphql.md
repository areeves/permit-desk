# 0002: REST rather than GraphQL

**Status:** Accepted

**Context:** One first-party client and screens with predictable data needs.

**Decision:** REST with an OpenAPI description and a generated client.

**Consequences:** Straightforward authorization and caching. Some screens may need purpose-built endpoints. Revisit if clients or data shapes multiply.
