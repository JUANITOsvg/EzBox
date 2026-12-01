# Etapa 1: compila el servidor con el wrapper de Gradle.
FROM eclipse-temurin:17-jdk AS compilacion
WORKDIR /src
COPY gradlew settings.gradle.kts build.gradle.kts ./
COPY gradle ./gradle
RUN ./gradlew --no-daemon dependencies > /dev/null
COPY src ./src
RUN ./gradlew --no-daemon bootJar -x test

# Etapa 2: imagen liviana solo con la JRE y el jar.
FROM eclipse-temurin:17-jre
WORKDIR /app
# Logs con acentos correctos (la JRE 17 toma la codificación del sistema).
ENV LANG=C.UTF-8
RUN useradd --system --uid 1001 ezbox
COPY --from=compilacion /src/build/libs/ezbox-servidor-1.0.0.jar app.jar
USER ezbox
EXPOSE 8080
# Respeta el límite de memoria del contenedor (planes gratuitos de 512 MB).
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "/app/app.jar"]
