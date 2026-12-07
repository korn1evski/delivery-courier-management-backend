# One Dockerfile for every service. docker-compose passes SERVICE as a build argument.
FROM maven:3.9-eclipse-temurin-21 AS build
ARG SERVICE
WORKDIR /workspace
COPY pom.xml .
COPY api-gateway/pom.xml api-gateway/
COPY simulation-service/pom.xml simulation-service/
COPY order-service/pom.xml order-service/
COPY statistics-service/pom.xml statistics-service/
RUN mvn -q -B -pl ${SERVICE} -am dependency:go-offline || true
COPY . .
RUN mvn -q -B -pl ${SERVICE} -am package -DskipTests

FROM eclipse-temurin:21-jre
ARG SERVICE
WORKDIR /app
COPY --from=build /workspace/${SERVICE}/target/${SERVICE}-*.jar app.jar
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
