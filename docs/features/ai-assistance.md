# AI assistance

AI reduces typing and checking. It never decides.

## Use cases

| ID | Feature | Input | Output |
| --- | --- | --- | --- |
| AI-1 | Draft from description | free text | suggested form values; unknown fields stay empty |
| AI-2 | Insurance certificate check | uploaded PDF | insured name, coverage amount and dates, with problems flagged |

AI-2 flags a certificate that expires before teardown ends, names a different organizer, or has less than the required coverage. The model extracts the values; Java code compares them.

For AI-1, relative dates such as "tomorrow" resolve in the applicant's time zone. The browser sends its IANA time zone with the draft request, the server validates it and falls back to UTC, and the draft form shows which time zone will be sent. Deadlines and permit validity do not use the browser's time zone.

## Rules

- Suggestions are visibly marked until a person accepts or edits them. An application cannot be submitted while any are unchecked.
- A suggestion only fills a field that is empty. A field with a value keeps it, and the suggestion is offered next to it.
- A suggested date is shown by the time fields and fills in none of them.
- Each extracted value shows where it came from when possible.
- Every feature has a manual path.
- The app runs without an API key, using a local model or canned responses.

## Measuring quality

A synthetic data set with planted defects has known answers. See [testing and CI](../architecture/testing-and-ci.md).

## Later

Route map checks, plain-language summaries for reviewers, and drafted change requests.
