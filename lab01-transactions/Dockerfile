FROM maven:3.9-eclipse-temurin-17 AS build

WORKDIR /app

COPY pom.xml .
COPY lab01-transactions/pom.xml lab01-transactions/
COPY lab01-transactions/src lab01-transactions/src

RUN mvn -q -f pom.xml package -pl lab01-transactions -am -DskipTests

FROM eclipse-temurin:17-jre

WORKDIR /app

COPY --from=build /app/lab01-transactions/target/lab01-transactions-1.0-SNAPSHOT.jar app.jar

CMD ["java", "-jar", "app.jar"]
