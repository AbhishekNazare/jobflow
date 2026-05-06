FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
COPY src ./src
RUN mvn -q -DskipTests package && \
    ls -la target && \
    JAR=$(ls target/*.jar | grep -v '\.original$' | head -n 1) && \
    echo "Using jar: $JAR" && \
    cp "$JAR" /app/app.jar


FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/app.jar /app/app.jar
EXPOSE 8080
ENTRYPOINT ["java","-jar","/app/app.jar"]
