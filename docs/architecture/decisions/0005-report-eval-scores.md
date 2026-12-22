# 0005: Report evaluation scores, do not gate on them

**Status:** Accepted

**Context:** CI failed a change when AI scores dropped 10 points below a recorded baseline. It then failed at random: two runs scored drafts at 59% against a baseline of 69%, with the same misses, and the cause is not known. One empty model answer also moves a score by about 15 points on the small set used in CI.

**Decision:** The evaluation run reports scores beside the baseline and never fails on a score.

**Consequences:** No false failures, but a real drop in quality is caught only if someone reads the report. A gate can return once the cause is known and the scores are steady.
