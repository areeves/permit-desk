# Instructions for coding agents

- Read `docs/architecture/overview.md` and the spec for the feature before changing code.
- Follow the layout in `docs/architecture/repo-layout.md`.
- AI features suggest; they never approve, reject or issue anything.
- Business rules (routing, state transitions) are plain Java, not prompts.
- Tests must run without a network connection or AI API key.
- All data is synthetic.
- If code and docs disagree, say so in the pull request and update one of them.
- Before pushing, run the checks listed under "Develop" in `README.md`.
- Process, conventions and what to do without a local Maven: `docs/architecture/working-agreement.md`.

## Java readability

- Prefer guard clauses and early returns to nested conditionals.
- Extract a named method rather than nesting more than three levels.
- If PMD flags cognitive complexity, refactor. Don't suppress it without asking me.
