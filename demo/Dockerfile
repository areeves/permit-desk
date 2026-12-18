# The image tag and the playwright version in package.json must match: the image holds the
# browsers that exact version expects.
FROM mcr.microsoft.com/playwright:v1.66.1-noble

# The recording is cut and converted with ffmpeg.
RUN apt-get update \
    && apt-get install -y --no-install-recommends ffmpeg \
    && rm -rf /var/lib/apt/lists/*

WORKDIR /demo
COPY package.json package-lock.json ./
RUN npm ci
COPY tsconfig.json ./
COPY src ./src

ENTRYPOINT ["node_modules/.bin/tsx", "src/record.ts"]
