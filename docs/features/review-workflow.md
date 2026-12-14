# Review and issuance

## Use cases

| ID | As | I can | Done when |
| --- | --- | --- | --- |
| REV-1 | Coordinator | see a queue sorted by event date | events starting within 14 days stand out (blocked items come with REV-3) |
| REV-2 | Coordinator | confirm the departments an application is routed to | each suggestion shows the rule that caused it |
| REV-3 | Coordinator | see venue and time clashes | overlapping applications are listed |
| REV-4 | Reviewer | approve, reject or request changes | a comment is required for the last two |
| REV-5 | Coordinator | issue the permit | possible only when every required review approves |
| REV-6 | Anyone with access | read the history | it shows who did what and when |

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
