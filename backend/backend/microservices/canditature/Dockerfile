# Build the jar first: mvn clean package
FROM eclipse-temurin:17-jre
EXPOSE 8085
ADD target/canditature-0.0.1-SNAPSHOT.jar canditature.jar
ENTRYPOINT ["java", "-jar", "canditature.jar"]
