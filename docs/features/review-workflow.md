# Review and issuance

## Use cases

| ID | As | I can | Done when |
| --- | --- | --- | --- |
| REV-1 | Coordinator | see a queue sorted by event date | events starting within 14 days stand out, and ones that clash with another application say so |
| REV-2 | Coordinator | confirm the departments an application is routed to | each suggestion shows the rule that caused it |
| REV-3 | Coordinator | see venue and time clashes | overlapping applications are listed, and the queue marks them |
| REV-4 | Reviewer | approve, reject or request changes | a comment is required for the last two |
| REV-5 | Coordinator | issue the permit | possible only when every required review approves, and no permit is already issued for the same venue and time |
| REV-6 | Anyone with access | read the history | it shows who did what and when; coordinators read it on the application screen |

## Routing rules (starting set)

| Condition | Department |
| --- | --- |
| Road closure | Police, Transportation |
| Attendance of 500 or more | Police |
| Tents or open flame | Fire |
| Alcohol | Police |
| Food vendors | Health |
| Venue is a park | Parks |

The thresholds are invented for the demo.

Routing rules only suggest. The coordinator confirms the list, and may add or remove departments. If no rule applies, the coordinator must still choose at least one department. An application can be routed once; what happens after a department asks for changes is covered with REV-4.

## Venue clashes

- Two applications clash when they use the same venue and their setup-to-teardown times overlap. Windows that only touch, one ending as the next begins, do not clash.
- An application is compared with every other one that still holds its venue and times: submitted, in review, changes requested, approved or issued. Drafts, rejected and withdrawn applications are ignored.
- A clash is a warning. The coordinator sees it in the queue and on the application, and can still send it to review.
- A clash stops a permit only when the other application is already issued. A clash with one that is merely approved stays a warning, so the first permit issued wins and the other cannot be issued.
- Clashes are worked out when the coordinator looks, so they follow edits and resubmissions. Nothing is stored.

## Decisions

- A reviewer sees only applications sent to their department, with the documents and history. Other applications look like they do not exist.
- Each department decides once per round. A comment, up to 2,000 characters, is required to reject or request changes.
- One rejection rejects the application. It is approved when every department has approved.
- While changes are requested no department can decide. The applicant edits and resubmits; see [resubmission](../architecture/workflow.md#resubmission).
- A decision names the revision the reviewer read, so one made on a copy from before a resubmission is refused.
- The history shows each decision and comment to the applicant and to every reviewing department.

## Issuing a permit

- Only an approved application can be issued a permit. The coordinator sees approved applications in a list under the routing queue.
- Issuing is refused (409) when another application at the same venue with an overlapping time is already issued. The screen says so and disables the button; the server checks again at the moment of issuing, and takes turns per venue so two permits cannot both pass.
- Issuing writes a `PERMIT_ISSUED` history entry with the coordinator as actor.
- An issued permit is final. Withdrawing is not allowed after issue.
