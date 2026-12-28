# 1) Build the React page into the backend's static folder
FROM node:22-alpine AS ui
WORKDIR /app
COPY frontend/package*.json frontend/
RUN cd frontend && npm install
COPY frontend frontend
COPY backend backend
RUN cd frontend && npm run build

# 2) Build the Spring Boot jar (page included)
FROM maven:3.9-eclipse-temurin-21 AS jar
WORKDIR /app
COPY --from=ui /app/backend backend
RUN cd backend && mvn -B -q -DskipTests package

# 3) Small runtime image
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=jar /app/backend/target/roti-ledger.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-Xmx300m", "-jar", "app.jar"]
