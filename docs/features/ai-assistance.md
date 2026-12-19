# AI assistance

AI reduces typing and checking. It never decides.

## Use cases

| ID | Feature | Input | Output |
| --- | --- | --- | --- |
| AI-1 | Draft from description | free text | suggested form values; unknown fields stay empty |
| AI-2 | Insurance certificate check | uploaded PDF | insured name, coverage amount and dates, with problems flagged |

AI-2 flags a certificate that expires before teardown ends, names a different organizer, or has less than the required coverage. The model extracts the values; Java code compares them.

AI-2 rules:

- The required coverage is $1,000,000 for every event.
- A flag is a warning. It never stops a submission, and nothing is approved or rejected because of it.
- The applicant and the coordinator see the check. Reviewers do not.
- A check starts when a certificate is uploaded and is replaced when a new one is uploaded. A failed check can be run again.
- Only PDFs with a text layer are read. A scan or photo shows "could not be read", and a person reads the certificate. Submitting is still allowed.
- A value the model could not find is flagged for a person to check by hand.
- Names are equal once case, accents, punctuation and words such as "Inc" and "LLC" are set aside. Anything else is flagged as a different organizer.
- "Expires before teardown ends" compares the expiry day with the day teardown ends in the city's time zone (`CITY_TIME_ZONE`, UTC by default).
- Flags are worked out each time they are shown, so fixing the organizer or the teardown time on the application clears them.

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

Real use is measured from a stored history. See [AI integration](../architecture/ai.md#history).

- Every suggestion request and certificate check is kept, with the text the model read and the values it returned. For a suggestion, the history also holds what the applicant accepted when they checked each value.
- It is kept while the application exists.
- Only coordinators can read it, and only once the application has left draft.

## Later

Route map checks, plain-language summaries for reviewers, and drafted change requests.
