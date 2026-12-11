# API de CostoClaro: se compila con Maven y corre sobre una imagen liviana de Java 17.
FROM maven:3.9-eclipse-temurin-17 AS compilacion
WORKDIR /app
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src ./src
RUN mvn -B -q package -DskipTests

FROM eclipse-temurin:17-jre
ENV TZ=America/Argentina/Buenos_Aires \
    PERFIL=prod
WORKDIR /app
RUN useradd --system --create-home costoclaro
COPY --from=compilacion /app/target/costoclaro-api-*.jar costoclaro-api.jar
USER costoclaro
EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "costoclaro-api.jar"]
