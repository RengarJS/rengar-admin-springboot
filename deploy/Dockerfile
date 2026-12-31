FROM eclipse-temurin:21-jre
WORKDIR /app
COPY target/rengar-admin-springboot-*.jar ./server.jar
USER 10001:10001
ENV SPRING_PROFILES_ACTIVE=prod API_HOST=0.0.0.0 API_PORT=8000
EXPOSE 8000
ENTRYPOINT ["java","-Djava.awt.headless=true","-jar","server.jar","--init.task="]
