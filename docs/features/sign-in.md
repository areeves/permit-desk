# Sign-in and roles

## Use cases

| ID | As | I can | Done when |
| --- | --- | --- | --- |
| ID-1 | Any user | sign in with email and password | I see my name and role |
| ID-2 | Any user | stay signed in while I work | reloading the page keeps my session |
| ID-3 | Any user | sign out | the session no longer works |

## Roles

`APPLICANT`, `COORDINATOR`, `REVIEWER` and `ADMIN`. Each user has one. A reviewer belongs to exactly one department; other roles have none.

## Demo accounts

Seeded at startup when `app.demo-users.enabled` is true (the default). All share the password in `DEMO_PASSWORD`.

| Email | Role |
| --- | --- |
| `applicant@example.com`, `applicant2@example.com` | Applicant (two, to show that applicants only see their own applications) |
| `coordinator@example.com` | Coordinator |
| `police@example.com`, `fire@example.com`, `parks@example.com`, `transportation@example.com`, `health@example.com` | Reviewer for that department |
| `admin@example.com` | Administrator |

These accounts are for local demos. Set `DEMO_USERS_ENABLED=false` anywhere others can reach the app.

## Not included

Registration, password reset, account lockout and rate limiting.
