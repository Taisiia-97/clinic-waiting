# 1. Build the Angular pages
FROM node:24-slim AS pages
WORKDIR /pages
COPY frontend/package.json frontend/package-lock.json ./
RUN npm ci --no-audit --no-fund
COPY frontend/ ./
RUN npm run build

# 2. Build the backend, with the pages inside
FROM maven:3.9-eclipse-temurin-21 AS backend
WORKDIR /backend
COPY backend/pom.xml ./
RUN mvn -B -q dependency:go-offline
COPY backend/src ./src
COPY --from=pages /pages/dist/clinic-waiting-frontend/browser ./src/main/resources/static
# The tests need Docker, so they run before the merge and not here
RUN mvn -B -q package -DskipTests \
    && java -Djarmode=tools -jar target/clinic-waiting-backend-*.jar extract --destination app \
    && mv app/clinic-waiting-backend-*.jar app/app.jar

# 3. The small image that runs on the server
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=backend /backend/app ./
RUN useradd --system clinic
ENV SPRING_PROFILES_ACTIVE=prod
# Settings for a small server with 512 MB of memory
ENV JAVA_TOOL_OPTIONS="-XX:+UseSerialGC -XX:TieredStopAtLevel=1 -XX:MaxRAMPercentage=50 -Xss512k"
# Start the app once without a database, to save its loaded classes. This makes the real start faster.
RUN STAFF_PASSWORD_HASH=not-used java -XX:ArchiveClassesAtExit=app.jsa -Dspring.context.exit=onRefresh -jar app.jar \
    --spring.datasource.url=jdbc:postgresql://not-used/not-used \
    --spring.liquibase.enabled=false \
    --spring.jpa.hibernate.ddl-auto=none \
    --spring.jpa.database-platform=org.hibernate.dialect.PostgreSQLDialect \
    --spring.jpa.properties.hibernate.boot.allow_jdbc_metadata_access=false
USER clinic
CMD ["java", "-XX:SharedArchiveFile=app.jsa", "-jar", "app.jar"]
