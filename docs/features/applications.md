# Applications

## Use cases

| ID | As | I can | Done when |
| --- | --- | --- | --- |
| APP-1 | Applicant | sign in and see my applications | each shows its status and any open request |
| APP-2 | Applicant | describe my event in plain language | a draft form is filled in for me to correct |
| APP-3 | Applicant | complete the form by hand | I never need the AI feature to apply |
| APP-4 | Applicant | upload attachments | type and size limits are enforced, and the file is what it claims to be |
| APP-5 | Applicant | see what is missing before submitting | each gap says how to fix it |
| APP-6 | Applicant | submit or withdraw | the change appears in the history |
| APP-7 | Applicant | answer a change request | the application returns to the reviewer who asked |

## Core fields

Event name and type, organizer contact, venue, setup start, event start and end, teardown end, expected attendance, and yes/no questions for road closure, alcohol, food vendors, amplified sound, tents and open flame.

## Required attachments

| Attachment | Required when |
| --- | --- |
| Certificate of insurance | always |
| Site plan | the event has tents or food vendors |
| Route map | the event closes a road |

The server decides this from the saved details, so the form refreshes the list after each save. A site plan or route map can still be uploaded when it is not required.

## Rules

- A draft can be saved with any details missing. Blank text counts as empty.
- Only a draft can be edited. Saving sends the `version` that was last read, and a stale version is refused so two tabs cannot overwrite each other.
- Submitting needs: event name, type, venue, organizer name and email, expected attendance of at least 1, and all four times in order (setup, event start, event end, teardown). The reply names every problem at once.
- An application can be withdrawn at any stage before it is rejected or issued.
- Submitting also needs every suggested value to be checked, and the reply lists each unchecked field (`suggestions.<field>`). A request that is still running, or that failed, does not stop a submission.
- Applicants only ever see their own applications.
- Times are stored in UTC and shown in the browser's time zone.
- Documents: PDF, PNG or JPEG, up to 10 MB each, one per kind (uploading again replaces it). The type is read from the file's first bytes, not from its name. Uploaded names are cleaned for display and never used on disk.
- Documents can be added, replaced and removed only while the application is editable.
- Submitting also needs every required document, and the reply lists each missing one by name (`attachments.<KIND>`).
- A stage is not asked about yet, so it does not trigger a site plan.
