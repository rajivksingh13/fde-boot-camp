# Build the jar first: .\gradlew bootJar
FROM eclipse-temurin:21-jre
WORKDIR /app
RUN useradd --system --no-create-home app
COPY build/libs/app.jar app.jar
# not as root: if somebody breaks in, he can do little
USER app
EXPOSE 8082
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "app.jar"]
