FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
COPY src ./src
RUN mvn -B -DskipTests package
FROM eclipse-temurin:21-jre
WORKDIR /app
RUN groupadd -r devtrack && useradd -r -g devtrack devtrack
COPY --from=build /app/target/*.jar app.jar
USER devtrack
EXPOSE 8080
ENTRYPOINT ["java","-jar","app.jar"]
