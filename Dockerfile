FROM eclipse-temurin:21-jre

WORKDIR /app

COPY src/ .
COPY sql/*.sql ./init.sql
EXPOSE 5000

CMD ["java", "-cp", ".", "serveur.server.ChatServer"]