# Compiled inside Docker: Maven and Java are not needed on the computer
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml ./
COPY src ./src
# One shared Maven cache, used by one service at a time (less memory, fewer downloads)
RUN --mount=type=cache,id=jobboard-m2,target=/root/.m2,sharing=locked mvn -q -B clean package -Dmaven.test.skip=true

FROM eclipse-temurin:17-jre
EXPOSE 8085
COPY --from=build /app/target/canditature-0.0.1-SNAPSHOT.jar canditature.jar
ENTRYPOINT ["java", "-jar", "canditature.jar"]
