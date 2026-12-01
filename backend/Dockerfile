# Build the jar first: ./mvnw -q package -DskipTests
FROM eclipse-temurin:25-jre
WORKDIR /app
COPY target/message-board-*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "app.jar"]
