FROM eclipse-temurin:17-jre
WORKDIR /app
COPY target/user-management-demo-0.0.1-SNAPSHOT.jar app.jar
COPY truststore.jks truststore.jks
EXPOSE 8080
ENTRYPOINT ["java", "-Djavax.net.ssl.trustStore=truststore.jks", "-Djavax.net.ssl.trustStorePassword=Truststore@2026", "-jar", "app.jar"]