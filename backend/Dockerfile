FROM eclipse-temurin:25-jdk-noble AS build
WORKDIR /app

# Dependencies go in their own layer so code-only changes skip the download
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN ./mvnw -B -ntp dependency:go-offline

COPY src/ src/
RUN ./mvnw -B -ntp -DskipTests package

FROM eclipse-temurin:25-jre-noble
WORKDIR /app
RUN useradd --system --uid 10001 meetflow
COPY --from=build /app/target/*.jar app.jar
USER meetflow
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
