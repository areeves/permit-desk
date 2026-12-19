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
| `PUT /applications/{id}` | replace the details of a draft or requested change; the body is the whole form plus the `version` last read |
| `POST /applications/{id}/submit` | submit or resubmit |
| `POST /applications/{id}/withdraw` | withdraw |
| `GET /applications/{id}/attachments` | each kind of document: whether it is required, why, and what has been uploaded |
| `POST /applications/{id}/attachments` | upload one document (`multipart/form-data` with `kind` and `file`); replaces any earlier one of that kind |
| `GET /applications/{id}/attachments/{attachmentId}/content` | download |
| `DELETE /applications/{id}/attachments/{attachmentId}` | remove |
| `GET /venues` | the fixed list of venues |
| `POST /applications/{id}/attachments` | upload |
| `GET /coordinator/applications` | applications waiting to be routed, soonest event first, each with `clashes`, the number of other applications that clash with it (coordinator only) |
| `GET /coordinator/applications/{id}` | the application, suggested departments with reasons, all departments, any reviews, and `clashes`: the other applications at the same venue at an overlapping time |
| `PUT /coordinator/applications/{id}/routing` | confirm departments (`{"departments": ["POLICE"]}`); starts the review. 400 for none or an unknown code, 409 unless submitted |
| `GET /coordinator/applications/approved` | approved applications waiting for a permit, soonest event first, each with `clashes` (coordinator only) |
| `POST /coordinator/applications/{id}/permit` | issue the permit and return the same detail as above. 409 unless approved, or when an already issued application clashes with it |
| `GET /coordinator/applications/{id}/history` | the audit trail of any application that has left draft |
| `GET /reviewer/applications` | applications waiting for the reviewer's department, soonest event first (reviewer only) |
| `GET /reviewer/applications/{id}` | the application, the department's review, documents and history |
| `GET /reviewer/applications/{id}/attachments/{attachmentId}/content` | download |
| `POST /reviewer/applications/{id}/decision` | `{"decision": "APPROVE", "comment": "...", "revision": 1}`, or `REJECT` or `REQUEST_CHANGES`. 400 without a required comment, 409 if not in review, already decided or an old revision |
| `GET /applications/{id}/history` | audit trail |
| `GET /applications/{id}/draft-suggestions` | the latest suggestions for a draft: `status` (`NONE`, `PENDING`, `DONE` or `FAILED`), the values, and `unchecked`, the fields a person has not checked yet |
| `POST /applications/{id}/draft-suggestions` | ask for suggestions from a description (`{"description": "...", "timeZone": "America/New_York"}`); answers 202 and the work runs in the background. 409 unless a draft, or while a request is running or suggestions are unchecked |
| `POST /applications/{id}/draft-suggestions/checked` | record that fields were checked (`{"id": 5, "fields": ["tents"]}`); 409 if those suggestions were replaced |
| `GET /applications/{id}/certificate-check` | the check of the uploaded certificate of insurance: `status` (`NONE`, `PENDING`, `DONE`, `FAILED` or `UNREADABLE`) and, once `DONE`, the values read and the `flags` |
| `POST /applications/{id}/certificate-check` | run a failed check again; answers 202. 409 unless the check failed |
| `GET /coordinator/applications/{id}/certificate-check` | the same check for a coordinator. Reviewers have no route to it |
| `GET /coordinator/applications/{id}/ai-history` | every suggestion request (`draftSuggestions`) and certificate check (`certificateChecks`) kept for an application, newest first, with the text the model read, the values it returned and, for suggestions, what the applicant accepted. 404 while the application is a draft |

Status codes: 404 for an application the caller does not own, 409 for a stale `version` or a change the workflow does not allow, 422 with an `errors` map (field name to message) when a submission is incomplete, 413 for a file over 10 MB, 415 for a file that is not a PDF, PNG or JPEG.

State changes are explicit actions, not edits to a status field. The TypeScript client is generated from the OpenAPI document.
