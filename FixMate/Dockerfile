# Stage 1: Build the application JAR using Maven Wrapper and JDK 25
FROM eclipse-temurin:25-jdk AS build
WORKDIR /app

COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN chmod +x mvnw && ./mvnw dependency:go-offline -B

COPY src/ src/
RUN ./mvnw package -DskipTests -B

# Stage 2: Minimal runtime image with JRE 25 and non-root user
FROM eclipse-temurin:25-jre AS runtime
WORKDIR /app

RUN groupadd --system fixmate && useradd --system --gid fixmate fixmate

COPY --from=build --chown=fixmate:fixmate /app/target/fixmate-*.jar /app/app.jar

USER fixmate
EXPOSE 8080

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
