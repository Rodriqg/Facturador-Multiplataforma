FROM maven:3.9.11-eclipse-temurin-21-alpine AS build
WORKDIR /workspace

COPY pom.xml ./
COPY .mvn .mvn
COPY src ./src

RUN mvn -B -DskipTests package

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

RUN apk add --no-cache curl

COPY --from=build /workspace/target/*.jar /tmp/app.jar

# Se despliega "explotado", no como jar ejecutable. OpenUBL XSender descubre sus
# rutas de Camel escaneando un paquete, y dentro del jar anidado de Spring Boot
# (BOOT-INF/classes, BOOT-INF/lib/*.jar) ese escaneo no encuentra nada: Camel
# arranca con cero rutas y el envio a SUNAT muere con "No consumers available on
# endpoint: direct://xsender-billService". Extraido, el classpath es plano, que
# es el mismo que ven los tests. Ver docs/entregables.md, E20.
RUN java -Djarmode=tools -jar /tmp/app.jar extract --destination /app && rm /tmp/app.jar

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
