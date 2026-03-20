# Etapa 1: Build
FROM maven:3.9-eclipse-temurin-17-alpine AS build
WORKDIR /app

# Copiar archivos de configuración
COPY pom.xml .
COPY src ./src

# Construir la aplicación
RUN mvn clean package -DskipTests

# Etapa 2: Runtime
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app

# Crear directorios necesarios
RUN mkdir -p /var/veridico/immutable /var/veridico/backup /var/log/veridico

# Copiar el JAR desde la etapa de build
COPY --from=build /app/target/*.jar app.jar

# Usuario no-root para seguridad
RUN addgroup -g 1001 veridico && \
    adduser -D -u 1001 -G veridico veridico && \
    chown -R veridico:veridico /var/veridico /var/log/veridico /app

USER veridico

# Puerto de la aplicación
EXPOSE 8080

# Health check
HEALTHCHECK --interval=30s --timeout=3s --start-period=60s \
  CMD wget --no-verbose --tries=1 --spider http://localhost:8080/api/actuator/health || exit 1

# Ejecutar la aplicación
ENTRYPOINT ["java", "-Djava.security.egd=file:/dev/./urandom", "-jar", "app.jar"]
