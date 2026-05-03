FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /workspace

COPY pom.xml mvnw ./
COPY .mvn .mvn
COPY common common
COPY alert-detection-service alert-detection-service

RUN chmod +x mvnw \
    && ./mvnw -N -DskipTests install \
    && ./mvnw -f common/pom.xml -DskipTests install \
    && ./mvnw -f alert-detection-service/pom.xml -DskipTests package

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /workspace/alert-detection-service/target/alert-detection-service-1.0.0-SNAPSHOT.jar app.jar
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
