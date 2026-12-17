# ---- Etape 1 : compilation avec Maven ----
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /workspace
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src ./src
RUN mvn -B -q package -DskipTests

# ---- Etape 2 : image d'execution legere (JRE seul, utilisateur non root) ----
FROM eclipse-temurin:17-jre
WORKDIR /app
RUN groupadd --system spring && useradd --system --gid spring spring \
    && mkdir -p /app/data && chown -R spring:spring /app
COPY --from=build /workspace/target/gestion-formations-*.jar app.jar
USER spring
EXPOSE 8081
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "/app/app.jar"]
