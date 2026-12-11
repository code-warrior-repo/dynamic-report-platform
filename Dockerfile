FROM gradle:8.14.3-jdk21 AS build
WORKDIR /workspace
COPY --chown=gradle:gradle . .
RUN gradle --no-daemon clean build
FROM eclipse-temurin:21-jre
WORKDIR /app
RUN mkdir -p /app/data && chown -R 10001:10001 /app
COPY --from=build /workspace/build/libs/*-2.1.0.jar /app/app.jar
USER 10001:10001
ENV SPRING_PROFILES_ACTIVE=prod PORTAL_DATA_DIR=/app/data
EXPOSE 8080
ENTRYPOINT ["java","-jar","/app/app.jar"]
