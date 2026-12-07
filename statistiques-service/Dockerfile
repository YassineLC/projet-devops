# Build multi-stage (contexte = racine du dépôt, comme les autres services)
# buildx : le jar est indépendant de l'architecture, il est compilé une seule fois en natif
FROM --platform=$BUILDPLATFORM eclipse-temurin:21-jdk@sha256:8ad118b146aa92da815b576441acd6b42b38236797ad0b6edc8c200b85bb0734 AS build
WORKDIR /build/statistiques-service
COPY statistiques-service/gradlew statistiques-service/settings.gradle statistiques-service/build.gradle ./
COPY statistiques-service/gradle/ gradle/
# Checkout Windows en CRLF : normaliser le script avant exécution Linux
RUN sed -i 's/\r$//' gradlew && chmod +x gradlew
RUN --mount=type=cache,target=/root/.gradle ./gradlew dependencies --no-daemon -q > /dev/null
COPY statistiques-service/src/ src/
RUN --mount=type=cache,target=/root/.gradle ./gradlew bootJar -x test --no-daemon

FROM eclipse-temurin:21-jre@sha256:d77e090ae1f6970c047b443c6f0a6c1358b0426d44432bb5a7753408cd43de0d
RUN groupadd --system --gid 10001 app && useradd --system --uid 10001 --gid app app
WORKDIR /app
COPY --from=build /build/statistiques-service/build/libs/statistiques-service-0.0.1-SNAPSHOT.jar app.jar
USER 10001
ENV JAVA_OPTS="-XX:MaxRAMPercentage=75.0"
EXPOSE 8080
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar app.jar"]
