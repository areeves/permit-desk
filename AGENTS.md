# Instructions for coding agents

- Read `docs/architecture/overview.md` and the spec for the feature before changing code.
- Follow the layout in `docs/architecture/repo-layout.md`.
- AI features suggest; they never approve, reject or issue anything.
- Business rules (routing, state transitions) are plain Java, not prompts.
- Tests must run without a network connection or AI API key.
- All data is synthetic.
- If code and docs disagree, say so in the pull request and update one of them.
- Before pushing, run the checks listed under "Develop" in `CONTRIBUTING.md`.
- Process, conventions and what to do without a local Maven: `docs/architecture/working-agreement.md`.

## Java readability

Deep indentation in this codebase usually comes from expressions nested inside method chains. When writing Java:

- Assign a nested builder or constructor call to a named local variable, then pass the variable.
- If a lambda body needs more than a line or two, move it into a named private method or use a method reference.
- Don't put a lambda inside another lambda's arguments; extract the inner step.
- Prefer guard clauses and early returns to nested conditionals.
- Aim to keep lines indented less than 32 spaces. This is a guideline; a clear line beats a contorted one.
