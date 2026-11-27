FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /src
COPY pom.xml .
RUN mvn -B dependency:go-offline
COPY src ./src
RUN mvn -B clean package -DskipTests

FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /src/target/ca-backend-1.0.0.jar app.jar
COPY assets ./assets
EXPOSE 8080
ENTRYPOINT ["java","-Xmx600m","-XX:MaxMetaspaceSize=180m","-Duser.timezone=Asia/Shanghai","-jar","app.jar"]
