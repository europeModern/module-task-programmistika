FROM maven:3.9-eclipse-temurin-17 AS build

WORKDIR /app

COPY pom.xml .
COPY lab01-transactions/pom.xml lab01-transactions/
COPY lab02-broker-comparison/pom.xml lab02-broker-comparison/
COPY lab02-broker-comparison/java lab02-broker-comparison/java

RUN mvn -q -f pom.xml package -pl lab02-broker-comparison -am -DskipTests

FROM eclipse-temurin:17-jre

WORKDIR /app

COPY --from=build /app/lab02-broker-comparison/target/lab02-broker-comparison-1.0-SNAPSHOT.jar app.jar

CMD ["java", "-jar", "app.jar"]
