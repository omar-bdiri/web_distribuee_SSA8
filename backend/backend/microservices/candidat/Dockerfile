# Build the jar first: mvn clean package
FROM eclipse-temurin:17-jre
EXPOSE 8081
ADD target/candidat-0.0.1-SNAPSHOT.jar candidat.jar
ENTRYPOINT ["java", "-jar", "candidat.jar"]
