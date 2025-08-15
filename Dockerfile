# ===== Build stage =====
FROM eclipse-temurin:21-jdk-alpine AS build
WORKDIR /app
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN chmod +x mvnw && ./mvnw -q -DskipTests dependency:go-offline
COPY src ./src
RUN ./mvnw -q -DskipTests package

# ===== Run stage =====
FROM eclipse-temurin:21-jre-alpine
ENV TZ=UTC \
    JAVA_OPTS="-Xms256m -Xmx512m"
WORKDIR /app
# Spring Boot 3.x default layered jar path
COPY --from=build /app/target/*.jar /app/app.jar
# Non-root user
RUN addgroup -S spring && adduser -S spring -G spring
USER spring
EXPOSE 8080
ENTRYPOINT ["sh","-c","java $JAVA_OPTS -jar /app/app.jar --spring.profiles.active=docker"]