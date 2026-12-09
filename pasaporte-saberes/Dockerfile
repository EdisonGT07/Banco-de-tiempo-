# Imagen del backend para desplegar en Render (u otro servicio con Docker).
# No se usa en desarrollo local: ahí se sigue corriendo con start.ps1 o mvnw.

# Etapa 1: compilar el proyecto con Maven y Java 21.
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -q -B dependency:go-offline
COPY src ./src
# Las pruebas se corren en local; una de ellas necesita Docker y no puede correr aquí.
RUN mvn -q -B package -DskipTests

# Etapa 2: imagen liviana solo con Java para ejecutar el .jar.
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/target/pasaporte-saberes-*.jar app.jar
# Render indica el puerto en la variable PORT; en otro entorno se usa 8080.
ENV JAVA_OPTS="-XX:MaxRAMPercentage=75"
EXPOSE 8080
CMD ["sh", "-c", "java $JAVA_OPTS -Dserver.port=${PORT:-8080} -jar app.jar"]
