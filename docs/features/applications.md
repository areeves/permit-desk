# Applications

## Use cases

| ID | As | I can | Done when |
| --- | --- | --- | --- |
| APP-1 | Applicant | sign in and see my applications | each shows its status and any open request |
| APP-2 | Applicant | describe my event in plain language | a draft form is filled in for me to correct |
| APP-3 | Applicant | complete the form by hand | I never need the AI feature to apply |
| APP-4 | Applicant | upload attachments | type and size limits are enforced |
| APP-5 | Applicant | see what is missing before submitting | each gap says how to fix it |
| APP-6 | Applicant | submit or withdraw | the change appears in the history |
| APP-7 | Applicant | answer a change request | the application returns to the reviewer who asked |

## Core fields

Event name and type, organizer contact, venue, setup start, event start and end, teardown end, expected attendance, and yes/no questions for road closure, alcohol, food vendors, amplified sound, tents and open flame.

## Required attachments

| Attachment | Required when |
| --- | --- |
| Certificate of insurance | always |
| Site plan | tents, vendors or a stage |
| Route map | road closure |

## Rules

- A draft can be saved with any details missing. Blank text counts as empty.
- Only a draft can be edited. Saving sends the `version` that was last read, and a stale version is refused so two tabs cannot overwrite each other.
- Submitting needs: event name, type, venue, organizer name and email, expected attendance of at least 1, and all four times in order (setup, event start, event end, teardown). The reply names every problem at once.
- An application can be withdrawn at any stage before it is rejected or issued.
- Applicants only ever see their own applications.
- Times are stored in UTC and shown in the browser's time zone. Attachments and the missing-attachment checks (APP-4, APP-5) come in a later change.
