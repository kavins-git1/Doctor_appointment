FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build
COPY pom.xml .
COPY src ./src
RUN mvn -B package
FROM eclipse-temurin:21-jre
COPY --from=build /build/target/prescripto-1.jar /app.jar
USER 10001:10001
ENTRYPOINT ["java","-XX:MaxRAMPercentage=60.0","-jar","/app.jar"]
