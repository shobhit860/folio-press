FROM node:22-alpine AS ui
WORKDIR /ui
COPY web/ .
RUN npm install --no-audit --no-fund && npm run build

FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
COPY src/ src/
COPY --from=ui /ui/dist/ src/main/resources/static/
RUN mvn -q -B clean package

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=build /app/target/folio.jar app.jar
USER 10001
EXPOSE 8080
ENTRYPOINT ["java","-XX:MaxRAMPercentage=56","-XX:ActiveProcessorCount=2","-jar","app.jar"]
