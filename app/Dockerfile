# ---------- compilar ----------
FROM eclipse-temurin:21-jdk AS build
WORKDIR /build
COPY . ./
RUN chmod +x mvnw && ./mvnw -q -DskipTests package

# ---------- ejecutar ----------
FROM eclipse-temurin:21-jre
WORKDIR /srv
RUN useradd -r -u 1001 appuser
COPY --from=build /build/target/*.jar app.jar
USER appuser
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=70"
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]