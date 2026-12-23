# Compila el proyecto y lo empaqueta en una imagen pequeña (funciona en servidores x86 y ARM, como Oracle Ampere).
FROM eclipse-temurin:21-jdk AS build
WORKDIR /app
COPY . .
RUN chmod +x gradlew && ./gradlew bootJar -x test --no-daemon

FROM eclipse-temurin:21-jre
WORKDIR /app
RUN useradd --system --no-create-home opa
COPY --from=build /app/build/libs/*-SNAPSHOT.jar app.jar
USER opa
EXPOSE 8080
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar app.jar"]
