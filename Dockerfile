# ===== Build stage =====
FROM eclipse-temurin:21-jdk-alpine AS build
WORKDIR /app

# Maven wrapper ve bağımlılıkları önceden indir (layer cache için)
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN chmod +x mvnw && ./mvnw -q -DskipTests dependency:go-offline

# Kaynak kod
COPY src ./src
RUN ./mvnw -q -DskipTests package

# ===== Run stage =====
FROM eclipse-temurin:21-jre-alpine

ENV TZ=UTC \
    JAVA_OPTS="-Xms256m -Xmx512m" \
    SPRING_PROFILES_ACTIVE=docker

WORKDIR /app

# Uygulama jar
COPY --from=build /app/target/*.jar /app/app.jar

# Keystore’u image içine koy (klasörü garanti oluştur)
RUN mkdir -p /app/config
COPY keystore/keystore.p12 /app/config/keystore.p12

# Non-root user
RUN addgroup -S spring && adduser -S spring -G spring
USER spring

# HTTPS portu
EXPOSE 8443

# Profil env’den override edilebilir
ENTRYPOINT ["sh","-c","java $JAVA_OPTS -jar /app/app.jar --spring.profiles.active=${SPRING_PROFILES_ACTIVE}"]