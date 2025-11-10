# Use official OpenJDK 17 JRE alpine image for smaller size
FROM eclipse-temurin:17-jre-alpine

# Set the working directory in the container
WORKDIR /app

# Copy the JAR file into the container
COPY target/marketing-backend-0.0.1-SNAPSHOT.jar app.jar
# Expose the port your app runs on
EXPOSE 5672

# Set environment variables if needed
# ENV JAVA_OPTS=""

# Run the application
ENTRYPOINT ["sh", "-c", "java -jar -Dspring.profiles.active=dev app.jar"]
