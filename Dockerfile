FROM eclipse-temurin:21-jdk-jammy as build
COPY . .
# Esta linha abaixo dá permissão de execução para o Maven Wrapper
RUN chmod +x mvnw
RUN ./mvnw clean package -DskipTests

FROM eclipse-temurin:21-jre-jammy
# Ajuste o caminho do JAR se o nome do seu projeto for diferente
COPY --from=build /target/*.jar app.jar
EXPOSE 8080
# O plano free do Render tem 512 MB para tudo: além do heap (Xmx), o Java usa memória
# para classes, código compilado e threads. Com o heap em 384 MB, a soma passava do limite.
ENV MALLOC_ARENA_MAX=2
ENTRYPOINT ["java","-Xms128m","-Xmx224m","-Xss512k","-XX:+UseSerialGC","-XX:ReservedCodeCacheSize=64m","-Dserver.tomcat.threads.max=40","-jar","/app.jar"]
