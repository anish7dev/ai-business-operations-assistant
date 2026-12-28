# Stage 1: Build the application

# This image contains:
# - Maven
# - Java 17 JDK
# - Build tools
# We use it to compile and package the application.
FROM maven:3.9.9-eclipse-temurin-17 AS build

WORKDIR /app

# Copy Maven configuration first
COPY pom.xml .

# Copy application source
COPY src ./src

# Build the Spring Boot executable JAR
RUN mvn -B -DskipTests package


# Stage 2: Run the application
# Notice that we're using JRE rather than JDK.
# Why?
# The application only needs the Java runtime to execute. It doesn't need Maven or the Java compiler.
# This reduces the final image size and attack surface.
FROM eclipse-temurin:17-jre

WORKDIR /app

# Create a non-root user
RUN groupadd --system spring && \
    useradd --system --gid spring spring

# Copy the executable JAR from the build stage
COPY --from=build /app/target/*.jar app.jar

# Run as non-root user
# Running applications as root inside containers unnecessarily increases security risk.
# We create a dedicated user and run the application under that account.
USER spring

# Application port
EXPOSE 8080

# Start Spring Boot
# This is the command Docker executes when the container starts.
ENTRYPOINT ["java", "-jar", "app.jar"]