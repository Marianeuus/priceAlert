# ---- Etapa 1: compilar con Maven ----
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app

# Primero solo el pom: así Docker cachea las dependencias si no cambian
COPY pom.xml .
RUN mvn -B -q dependency:go-offline

COPY src ./src
RUN mvn -B -q package -DskipTests

# ---- Etapa 2: imagen final, solo con el JRE ----
FROM eclipse-temurin:17-jre
WORKDIR /app

# No ejecutamos la aplicación como root
RUN useradd --system --uid 1001 appuser
COPY --from=build /app/target/*.jar app.jar
USER appuser

EXPOSE 8083
ENTRYPOINT ["java", "-jar", "app.jar"]
