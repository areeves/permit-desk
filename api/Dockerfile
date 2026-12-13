FROM maven:3.9-eclipse-temurin-25 AS build
WORKDIR /src
COPY pom.xml .
COPY src ./src
RUN --mount=type=cache,target=/root/.m2 mvn -B -ntp package -DskipTests -Dspotless.check.skip=true

FROM eclipse-temurin:25-jre-alpine
WORKDIR /app
COPY --from=build /src/target/permit-desk-api.jar app.jar
RUN mkdir -p /data/uploads && chown 1000 /data/uploads
USER 1000
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
