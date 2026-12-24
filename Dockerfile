FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build
COPY pom.xml .
COPY src/main src/main
RUN mvn -B -ntp -Dmaven.test.skip=true package

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /build/target/*.jar /app/api.jar
USER 10001
# Render supplies postgresql://user:password@host:port/database. JDBC receives credentials separately.
ENTRYPOINT ["sh", "-c", "export DB_ENDPOINT=${DATABASE_URL##*@}; unset DATABASE_URL; exec java -XX:MaxRAMPercentage=60 -jar /app/api.jar"]
