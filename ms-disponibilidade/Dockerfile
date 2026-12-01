FROM eclipse-temurin:25-jdk AS build

WORKDIR /app
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN chmod +x mvnw
COPY src/ src/
RUN ./mvnw -B -ntp verify

FROM eclipse-temurin:25-jre

WORKDIR /app
COPY --from=build /app/target/ms-disponibilidade-*.jar app.jar
USER 10001:10001
EXPOSE 8086
ENTRYPOINT ["java", "-jar", "app.jar"]
