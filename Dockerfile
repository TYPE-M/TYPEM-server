# 1단계: 빌드
FROM eclipse-temurin:21-jdk AS build
WORKDIR /app
COPY gradlew settings.gradle build.gradle ./
COPY gradle gradle
RUN sh ./gradlew dependencies --configuration runtimeClasspath --no-daemon
COPY src src
RUN sh ./gradlew bootJar --no-daemon

# 2단계: 실행
FROM eclipse-temurin:21-jre
WORKDIR /app
ENV TZ=Asia/Seoul SPRING_PROFILES_ACTIVE=prod
RUN useradd --system --no-create-home typem
COPY --from=build /app/build/libs/*.jar app.jar
USER typem
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
