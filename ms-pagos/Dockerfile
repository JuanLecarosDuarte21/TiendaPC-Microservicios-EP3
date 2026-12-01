# Etapa 1: Compilacion con Maven y Java 21
FROM maven:3.9-eclipse-temurin-21 AS build

WORKDIR /app

COPY pom.xml .

COPY src ./src

RUN --mount=type=cache,target=/root/.m2,sharing=locked \
    mvn -B -U clean package -DskipTests

# Etapa 2: Ejecucion del microservicio
FROM eclipse-temurin:21-jre

WORKDIR /app

RUN groupadd --system spring && useradd --system --gid spring spring

COPY --from=build /app/target/ms-pagos-0.0.1-SNAPSHOT.jar app.jar

USER spring

EXPOSE 8086

ENTRYPOINT ["java", "-jar", "app.jar"]