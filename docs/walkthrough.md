# Walkthrough: from application to permit

This follows one made-up event, the Harvest Street Fair, from a description to an issued permit. Each step has a screenshot. The text says everything you need, so the pictures can be skipped.

The screenshots use the fake AI provider, which returns the same canned answers every time. They are not a sample of the local model's quality. For example, the canned suggestion ticks tents, which the description never mentions, and leaves the venue for the applicant to fill in.

## Who takes part

- **Applicant:** organizes the event.
- **Coordinator:** city staff who routes the application and issues the permit.
- **Reviewers:** one for each department that has to agree.

To sign in as each of them, see the [demo accounts](features/sign-in.md#demo-accounts).

## 1. Describe the event

The applicant starts a new application and describes the event in plain words. The AI suggests values for some fields. Each one is marked as not checked, and the application cannot be submitted until the applicant has checked them all. The applicant fills in the rest by hand. Filling in the whole form by hand also works.

![The draft form after asking for suggestions. It says seven fields need checking. Event name and type of event are filled in, each marked "Suggested, not checked yet" with a "Looks right" button. Venue is empty.](images/1-suggestions.png)

## 2. Attach documents and submit

Saving the draft lists the documents this event needs: a certificate of insurance, and here also a site plan and a route map. The AI reads the certificate and compares it with the application. It only warns: a problem never stops the applicant from submitting.

![The documents section. The certificate of insurance is uploaded, and its check says "Nothing to flag", followed by the insured name, coverage of $1,000,000 and the dates it is valid. The site plan is uploaded too.](images/2-certificate-check.png)

## 3. Route to departments

The coordinator opens the submitted application and sees the same certificate check. Fixed rules, not the AI, suggest which departments should review it and say why. The coordinator can change the list before sending it.

![The list of departments. Fire, Health, Police and Transportation are ticked, each with the reason, such as "Has food vendors". Parks is not ticked. Below is a "Send to review" button.](images/3-routing.png)

## 4. Review

Each department's reviewer sees only the applications sent to that department. They read the details and documents, then approve, reject or request changes. A comment is required to reject or request changes. Here every department approves.

![The Fire reviewer's screen: links to the documents, a comment box reading "Tent spacing meets the fire code", and buttons to approve, request changes or reject.](images/4-decision.png)

## 5. Issue the permit

Once every department has approved, the coordinator issues the permit. The app refuses if another permit is already issued for the same venue at an overlapping time.

![The coordinator's screen: four department approvals with their comments, then the message "The permit has been issued" and the start of the history.](images/5-permit-issued.png)

## 6. See what happened

The applicant sees that the permit is issued. The history lists who did what, and when.

![The history, oldest first: started and submitted by the applicant, sent to review by the coordinator, approved by the Fire, Health, Police and Transportation reviewers with their comments, and permit issued by the coordinator.](images/6-history.png)

## More

- [Review and issuance rules](features/review-workflow.md)
- [AI assistance](features/ai-assistance.md)
- [Demo video](demo.md) of the same story
