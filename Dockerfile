# =============================================================================
# Image Docker multi-etapes
# Auteur : Mohamed EL AARAJ
#
# Pourquoi deux etapes ?
# L'etape de compilation necessite le JDK complet et Maven, soit environ 500 Mo
# de dependances. L'execution ne requiert que le JRE et le fichier JAR produit.
# Separer les deux permet de ne conserver que le strict necessaire dans l'image
# finale, qui passe ainsi d'environ 700 Mo a environ 250 Mo.
# =============================================================================

# ---------- Etape 1 : compilation ----------
FROM maven:3.9-eclipse-temurin-21 AS build

WORKDIR /build

# Le pom.xml est copie seul, avant les sources. Docker met en cache chaque
# instruction : tant que le pom ne change pas, la couche de telechargement des
# dependances est reutilisee. Copier tout le projet d'un coup invaliderait ce
# cache a chaque modification du code source.
COPY pom.xml .
RUN mvn dependency:go-offline -B

COPY src ./src
RUN mvn clean package -B -DskipTests

# ---------- Etape 2 : execution ----------
FROM eclipse-temurin:21-jre-alpine

# Un utilisateur non privilegie limite les degats en cas de compromission du
# conteneur : l'attaquant n'obtient pas les droits root sur l'hote.
RUN addgroup -S spring && adduser -S spring -G spring

WORKDIR /app

# Repertoire des donnees H2. Il appartient a l'utilisateur applicatif, sans
# quoi l'application ne pourrait pas y ecrire.
RUN mkdir -p /app/data && chown -R spring:spring /app

COPY --from=build --chown=spring:spring /build/target/todo-list-api.jar app.jar

USER spring

EXPOSE 8080

# Le volume permet de conserver la base entre deux redemarrages du conteneur.
VOLUME ["/app/data"]

# Verification periodique de l'etat de l'application. Docker et les
# orchestrateurs s'en servent pour redemarrer un conteneur devenu inoperant.
HEALTHCHECK --interval=30s --timeout=3s --start-period=40s --retries=3 \
  CMD wget -q --spider http://localhost:8080/actuator/health || exit 1

# exec form (crochets) et non shell form : le processus Java devient PID 1 et
# recoit directement les signaux systeme. En shell form, un shell intercepterait
# SIGTERM et l'arret propre ne fonctionnerait pas.
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75.0", "-jar", "app.jar"]
