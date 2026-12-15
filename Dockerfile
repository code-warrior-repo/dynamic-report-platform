FROM node:22-bookworm AS node
FROM gradle:8.14.3-jdk21 AS build
COPY --from=node /usr/local/bin/node /usr/local/bin/node
COPY --from=node /usr/local/lib/node_modules /usr/local/lib/node_modules
USER root
RUN ln -s /usr/local/lib/node_modules/npm/bin/npm-cli.js /usr/local/bin/npm
USER gradle
WORKDIR /workspace
COPY --chown=gradle:gradle . .
RUN gradle --no-daemon clean bootJar -x test
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /workspace/build/libs/dynamic-report-platform-4.22.0.jar /app/app.jar
USER 10001:10001
ENV SPRING_PROFILES_ACTIVE=prod,oracle
EXPOSE 8080
ENTRYPOINT ["java","-jar","/app/app.jar"]
