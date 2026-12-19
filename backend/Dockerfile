# ---- Etapa 1: compilar ----
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
# Cachear dependencias: copiar solo el pom primero
COPY pom.xml .
COPY .mvn/ .mvn/
RUN mvn -B -q dependency:go-offline -DskipTests || true
# Ahora el código y empaquetar (los tests usan Testcontainers; se corren aparte)
COPY src/ src/
RUN mvn -B -q clean package -DskipTests

# ---- Etapa 2: ejecutar ----
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/target/facturador-backend-0.1.0.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
