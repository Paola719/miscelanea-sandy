# Etapa 1: compilar el jar
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
# Las dependencias se descargan aparte para aprovechar la caché de Docker
COPY pom.xml .
RUN mvn -B dependency:go-offline
COPY src ./src
RUN mvn -B package -DskipTests

# Etapa 2: solo el JRE y el jar
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar

# Render termina el HTTPS antes de la app: así las redirecciones conservan https
ENV SERVER_FORWARD_HEADERS_STRATEGY=native

RUN adduser -D app
USER app
EXPOSE 8080

# Memoria ajustada a los 512 MB de Render. La zona horaria evita que las ventas se guarden en UTC.
ENTRYPOINT ["java", "-Xmx300m", "-XX:+UseSerialGC", "-Duser.timezone=America/Mexico_City", "-jar", "app.jar"]
