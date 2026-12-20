# The image tag and the @playwright/test version in package.json must match: the image holds the
# browsers that exact version expects. Build from the repository root, because the tests reuse
# the sign-in and applicant steps of the demo recorder (see docs/architecture/testing-and-ci.md).
FROM mcr.microsoft.com/playwright:v1.66.1-noble

WORKDIR /repo/e2e
COPY e2e/package.json e2e/package-lock.json ./
RUN npm ci
COPY e2e/ ./
COPY demo/src /repo/demo/src

ENTRYPOINT ["npx", "playwright", "test"]
CMD ["--project=chromium"]
