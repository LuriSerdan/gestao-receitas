# ---------------------------------------------------------------
# Imagem da aplicação para publicação na web (ex.: Render).
# Etapa 1 compila com Maven + Java 21; etapa 2 só executa o JAR.
# ---------------------------------------------------------------

# ===== Etapa 1: build =====
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app

# Baixa as dependências primeiro (fica em cache enquanto o pom.xml não muda)
COPY pom.xml .
RUN mvn -B -q dependency:go-offline

# Compila o projeto (os testes rodam no computador de desenvolvimento)
COPY src ./src
RUN mvn -B -q package -DskipTests

# ===== Etapa 2: execução =====
FROM eclipse-temurin:21-jre
WORKDIR /app

# Usuário sem privilégios para rodar a aplicação
RUN useradd --system --uid 1001 app
COPY --from=build /app/target/gestao-receitas-*.jar app.jar
USER app

# Ajustes de memória para planos gratuitos (512 MB):
# a JVM usa no máximo 70% da memória do container.
ENV JAVA_OPTS="-XX:MaxRAMPercentage=70 -XX:+UseSerialGC -Xss512k -XX:TieredStopAtLevel=1"

# A plataforma informa a porta pela variável PORT (application.properties: server.port=${PORT:8080})
EXPOSE 8080

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar app.jar"]
