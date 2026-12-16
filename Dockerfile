# STAGE 1 - Compilazione del frontend React
FROM node:24-alpine AS frontend

WORKDIR /app/frontend

# Copiamo prima i manifest per riutilizzare la cache delle dipendenze
# quando cambia soltanto il codice sorgente.
COPY frontend/package.json frontend/package-lock.json ./
RUN npm ci

COPY frontend/ .

# I test devono passare prima di generare i file statici.
RUN npm test && npm run build


# STAGE 2 - Compilazione del backend Spring Boot
FROM maven:3.9-eclipse-temurin-21 AS backend

WORKDIR /app/backend

COPY backend/ .

# Il pom.xml cerca il frontend in ../frontend/dist e lo incorpora
# nelle risorse statiche del JAR, evitando un secondo container.
COPY --from=frontend /app/frontend/dist /app/frontend/dist

# La fase package include la compilazione Java e i test.
RUN mvn clean package


# STAGE 3 - Ambiente di produzione
FROM eclipse-temurin:21-jre

WORKDIR /app

# Copiamo soltanto il JAR: Node.js, Maven e il compilatore
# non servono durante l'esecuzione dell'applicazione.
COPY --from=backend /app/backend/target/meteo-1.0.0.jar app.jar

# Limitiamo i privilegi del processo Java nel container.
USER 10001:10001

# Documentiamo la porta interna senza pubblicarla sull'host.
EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]
