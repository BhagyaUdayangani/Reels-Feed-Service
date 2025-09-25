FROM openjdk:17-jdk-slim
ENV PORT 8090
EXPOSE 8090
#COPY target/*.jar /opt/springboot-docker-demo.jar
ADD target/*.jar app.jar
ENTRYPOINT ["java", "-jar", "app.jar"]

