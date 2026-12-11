# API

JSON over REST under `/api/v1`. Errors use Problem Details (RFC 9457). Sign-in uses a session cookie; requests that change data send the `XSRF-TOKEN` cookie value in an `X-XSRF-TOKEN` header. Sign-in failures return a bare status code.

| Method and path | Purpose |
| --- | --- |
| `GET /config` | public settings, such as the city name |
| `POST /auth/login` | sign in (form-encoded `username` and `password`) |
| `POST /auth/logout` | sign out |
| `GET /auth/me` | the signed-in user |
| `GET /applications` | list, filtered by what the caller may see |
| `POST /applications` | create a draft |
| `GET /applications/{id}` | read one |
| `PATCH /applications/{id}` | edit a draft or requested change |
| `POST /applications/{id}/submit` | submit or resubmit |
| `POST /applications/{id}/attachments` | upload |
| `PUT /applications/{id}/routing` | coordinator confirms departments |
| `POST /reviews/{id}/decision` | approve, reject or request changes |
| `POST /applications/{id}/permit` | issue |
| `GET /applications/{id}/history` | audit trail |
| `POST /ai/drafts` | turn a description into suggested values |

State changes are explicit actions, not edits to a status field. The TypeScript client is generated from the OpenAPI document.
