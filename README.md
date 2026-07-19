# Todo List API

[![CI](https://github.com/mohamedelaaraj1/todo-list-api/actions/workflows/ci.yml/badge.svg)](https://github.com/mohamedelaaraj1/todo-list-api/actions/workflows/ci.yml)
[![Java](https://img.shields.io/badge/Java-21-orange.svg)](https://openjdk.org/projects/jdk/21/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.3.5-brightgreen.svg)](https://spring.io/projects/spring-boot)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)

API REST de gestion de tâches multi-utilisateurs, construite avec Spring Boot 3, Spring Security et JPA. Chaque utilisateur dispose de son propre espace isolé : tâches, catégories et statistiques.

Le projet met l'accent sur trois points souvent négligés dans les projets de démonstration : **l'isolation stricte des données entre utilisateurs**, **une authentification JWT correctement implémentée**, et **du code intégralement commenté** expliquant le *pourquoi* de chaque décision technique.

---

## Sommaire

- [Fonctionnalités](#fonctionnalités)
- [Stack technique](#stack-technique)
- [Démarrage rapide](#démarrage-rapide)
- [Interface de démonstration](#interface-de-démonstration)
- [Documentation de l'API](#documentation-de-lapi)
- [Points d'attention sécurité](#points-dattention-sécurité)
- [Architecture du projet](#architecture-du-projet)
- [Tests](#tests)
- [Docker](#docker)
- [Auteur](#auteur)

---

## Fonctionnalités

| Domaine | Détail |
|---|---|
| **Authentification** | Inscription, connexion, jeton JWT signé en HS256 |
| **Tâches** | Création, consultation, modification, suppression |
| **Statuts** | `TODO`, `IN_PROGRESS`, `DONE` |
| **Priorités** | `LOW`, `MEDIUM`, `HIGH`, `URGENT` |
| **Échéances** | Date d'échéance avec détection automatique des retards |
| **Catégories** | Regroupement par catégorie colorée, propre à chaque utilisateur |
| **Recherche** | Recherche textuelle insensible à la casse (titre et description) |
| **Filtres** | Combinables : statut, priorité, catégorie, texte |
| **Pagination** | Pagination et tri configurables, plafonnés à 100 éléments |
| **Statistiques** | Compteurs par statut pour le tableau de bord |
| **Documentation** | Swagger UI interactif avec authentification intégrée |
| **Interface web** | Page de démonstration fonctionnelle incluse |

---

## Stack technique

| Composant | Version | Rôle |
|---|---|---|
| Java | 21 (LTS) | Langage |
| Spring Boot | 3.3.5 | Framework applicatif |
| Spring Security | 6.x | Authentification et autorisation |
| Spring Data JPA | 3.x | Persistance et requêtes |
| Hibernate | 6.x | ORM |
| JJWT | 0.12.6 | Génération et validation des jetons |
| H2 Database | 2.x | Base de données (mode fichier) |
| SpringDoc OpenAPI | 2.6.0 | Documentation Swagger |
| JUnit 5 | 5.x | Tests d'intégration |
| Docker | — | Conteneurisation multi-étapes |

---

## Démarrage rapide

### Prérequis

- JDK 21 ou supérieur
- Maven 3.8+

### Lancement

```bash
git clone https://github.com/mohamedelaaraj1/todo-list-api.git
cd todo-list-api

mvn clean test      # exécute la suite de tests
mvn spring-boot:run # démarre l'application
```

L'application démarre sur `http://localhost:8080`.

> **Port déjà utilisé ?**
> Sous Windows : `netstat -ano | findstr :8080` puis `taskkill /PID <pid> /F`.
> Ou démarrez sur un autre port : `mvn spring-boot:run -Dspring-boot.run.arguments=--server.port=8081`

### Points d'entrée

| URL | Description |
|---|---|
| `http://localhost:8080/` | Interface de démonstration |
| `http://localhost:8080/swagger-ui.html` | Documentation interactive |
| `http://localhost:8080/h2-console` | Console de base de données |
| `http://localhost:8080/actuator/health` | État de l'application |

Paramètres de la console H2 : JDBC URL `jdbc:h2:file:./data/todo`, utilisateur `sa`, mot de passe vide.

---

## Interface de démonstration

Une interface web complète est servie à la racine. Elle permet de créer un compte, gérer ses tâches et catégories, filtrer et rechercher — sans outil externe.

Le jeton JWT y est conservé **en mémoire uniquement** (une simple variable JavaScript), ce qui signifie qu'il est perdu au rechargement de la page. Ce choix est volontaire pour une démonstration ; les alternatives et leurs compromis sont documentés dans le code.

---

## Documentation de l'API

### Authentification

| Méthode | Route | Description | Auth |
|---|---|---|---|
| `POST` | `/api/auth/register` | Créer un compte | Non |
| `POST` | `/api/auth/login` | Se connecter | Non |
| `GET` | `/api/auth/me` | Profil de l'utilisateur courant | Oui |

### Tâches

| Méthode | Route | Description |
|---|---|---|
| `GET` | `/api/tasks` | Lister avec filtres et pagination |
| `GET` | `/api/tasks/stats` | Statistiques par statut |
| `GET` | `/api/tasks/{id}` | Détail d'une tâche |
| `POST` | `/api/tasks` | Créer une tâche |
| `PUT` | `/api/tasks/{id}` | Remplacer une tâche |
| `PATCH` | `/api/tasks/{id}/status` | Changer uniquement le statut |
| `DELETE` | `/api/tasks/{id}` | Supprimer une tâche |

**Paramètres de `GET /api/tasks`** — tous optionnels et combinables :

| Paramètre | Valeurs | Exemple |
|---|---|---|
| `status` | `TODO`, `IN_PROGRESS`, `DONE` | `?status=TODO` |
| `priority` | `LOW`, `MEDIUM`, `HIGH`, `URGENT` | `?priority=URGENT` |
| `categoryId` | identifiant numérique | `?categoryId=1` |
| `search` | texte libre | `?search=rapport` |
| `page` | numéro de page (à partir de 0) | `?page=2` |
| `size` | taille de page (max 100) | `?size=50` |
| `sort` | champ et direction | `?sort=dueDate,asc` |

### Catégories

| Méthode | Route | Description |
|---|---|---|
| `GET` | `/api/categories` | Lister les catégories |
| `POST` | `/api/categories` | Créer une catégorie |
| `PUT` | `/api/categories/{id}` | Modifier une catégorie |
| `DELETE` | `/api/categories/{id}` | Supprimer (les tâches sont conservées) |

### Exemple complet

```bash
# 1. Créer un compte — le jeton est renvoyé directement
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"email":"demo@example.com","password":"motdepasse123","displayName":"Demo"}'

# 2. Conserver le jeton
TOKEN="coller-le-jeton-ici"

# 3. Créer une catégorie
curl -X POST http://localhost:8080/api/categories \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"name":"Travail","color":"#14919B"}'

# 4. Créer une tâche
curl -X POST http://localhost:8080/api/tasks \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"title":"Préparer la démonstration","priority":"HIGH","dueDate":"2026-08-15","categoryId":1}'

# 5. Rechercher avec filtres
curl "http://localhost:8080/api/tasks?status=TODO&search=démonstration" \
  -H "Authorization: Bearer $TOKEN"

# 6. Marquer comme terminée
curl -X PATCH http://localhost:8080/api/tasks/1/status \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"status":"DONE"}'
```

### Format des erreurs

Les erreurs suivent la RFC 7807 (*Problem Details for HTTP APIs*) :

```json
{
  "type": "https://api.mohamedelaaraj.com/errors/not-found",
  "title": "Not Found",
  "status": 404,
  "detail": "Tache introuvable : 42",
  "timestamp": "2026-07-19T14:30:00Z"
}
```

| Code | Signification |
|---|---|
| `400` | Données invalides ou mal formées |
| `401` | Jeton absent, invalide ou expiré |
| `404` | Ressource inexistante ou appartenant à un autre utilisateur |
| `409` | Conflit (email ou nom de catégorie déjà utilisé) |

---

## Points d'attention sécurité

Ces choix sont détaillés dans les commentaires du code source.

**Isolation des utilisateurs.** Aucune méthode de repository ne permet de charger une ressource par son seul identifiant. Toutes exigent également l'identifiant du propriétaire, et ce filtre fait partie de la requête SQL — il n'est pas appliqué après coup en Java.

**Absence de fuite d'information.** Accéder à la ressource d'un autre utilisateur renvoie `404`, pas `403`. Un `403` confirmerait l'existence de la ressource, ce qui constitue déjà une divulgation.

**Précédence des opérateurs dans la recherche.** Les parenthèses entourant le bloc `OR` de la requête de recherche sont critiques : `AND` étant prioritaire sur `OR` en SQL, leur absence contournerait le filtre sur le propriétaire dès qu'une recherche est lancée, exposant les tâches de tous les utilisateurs. Un test dédié (`searchDoesNotLeakAcrossUsers`) verrouille ce comportement.

**Protection contre l'énumération de comptes.** Un email inconnu et un mot de passe erroné produisent une réponse identique. Une vérification BCrypt est exécutée même lorsque le compte n'existe pas, contre une empreinte factice, afin d'égaliser les temps de réponse et neutraliser les attaques temporelles.

**Limite des 72 octets de BCrypt.** BCrypt tronque silencieusement au-delà du 72ᵉ octet. Sans la contrainte `@Size(max = 72)`, deux mots de passe différents partageant leurs 72 premiers octets seraient considérés identiques à la connexion.

**Payload JWT non chiffré.** Le contenu d'un jeton est encodé, pas chiffré : n'importe qui peut le lire. Seuls l'identifiant et l'email y figurent, jamais de donnée sensible.

**Échappement HTML côté client.** Les titres et descriptions proviennent des utilisateurs et sont insérés via `innerHTML`. Ils passent tous par une fonction d'échappement qui neutralise les tentatives d'injection de script.

---

## Architecture du projet

L'organisation suit un découpage **par fonctionnalité** plutôt que par couche technique. Tout ce qui concerne les tâches se trouve dans `task/`, plutôt que dispersé entre `controllers/`, `services/` et `repositories/`. Cette approche limite la navigation entre dossiers lors d'une modification.

```
src/main/java/com/mohamedelaaraj/todo/
├── TodoApplication.java              Point d'entrée
├── config/
│   ├── SecurityConfig.java           Chaîne de filtres, routes publiques
│   └── OpenApiConfig.java            Configuration Swagger
├── security/
│   ├── JwtService.java               Génération et validation des jetons
│   ├── JwtAuthenticationFilter.java  Filtre exécuté à chaque requête
│   ├── SecurityUser.java             Adaptateur vers UserDetails
│   └── CurrentUser.java              Annotation d'injection
├── common/
│   ├── ApiException.java             Exception métier avec code HTTP
│   └── ApiExceptionHandler.java      Gestionnaire global (RFC 7807)
├── user/
│   ├── AuthService.java              Inscription et connexion
│   ├── domain/                       Entité et repository
│   ├── dto/                          Objets de transfert
│   └── web/                          Contrôleur
├── task/                             Même structure
└── category/                         Même structure
```

---

## Tests

```bash
mvn clean test
```

La suite couvre l'application de bout en bout : filtre JWT, contrôleur, validation, service, JPA et base de données.

| Domaine | Points vérifiés |
|---|---|
| **Authentification** | Inscription, connexion, normalisation de l'email, doublons, mot de passe trop court, absence de fuite sur l'existence d'un compte |
| **Contrôle d'accès** | Refus sans jeton, refus d'un jeton falsifié, isolation en lecture, en accès direct par identifiant, en suppression, et lors d'une recherche |
| **Tâches** | Valeurs par défaut, titre obligatoire, détection de retard, non-signalement des tâches terminées, changement de statut, suppression, valeur d'énumération invalide |
| **Filtres** | Filtrage par statut, recherche insensible à la casse, recherche vide traitée comme absence de filtre, pagination, statistiques |
| **Catégories** | Création, unicité par utilisateur, même nom autorisé pour deux utilisateurs, format de couleur, rattachement croisé interdit, conservation des tâches à la suppression |

Chaque test s'exécute dans une transaction annulée automatiquement, sur une base H2 en mémoire distincte du fichier de développement.

---

## Docker

```bash
# Avec Docker Compose
docker compose up --build

# Ou directement
docker build -t todo-list-api .
docker run -p 8080:8080 -v todo-data:/app/data todo-list-api
```

L'image utilise une construction multi-étapes : le JDK et Maven servent à la compilation, seul le JRE est conservé dans l'image finale, qui passe ainsi d'environ 700 Mo à environ 250 Mo. Le conteneur s'exécute sous un utilisateur non privilégié et expose une sonde de santé.

### Configuration en production

| Variable | Description | Défaut |
|---|---|---|
| `APP_JWT_SECRET` | Secret de signature (32 caractères minimum) | valeur de développement |
| `SERVER_PORT` | Port d'écoute | `8080` |

> Le secret par défaut est une valeur de développement. En production, il doit provenir d'un gestionnaire de secrets et ne jamais être versionné.

---

## Auteur

**Mohamed EL AARAJ** — Ingénieur en transformation digitale

Spécialisé en Java JEE, Spring Boot, architecture microservices, Docker et intégration de solutions CRM et IA.

📄 **[Consulter mon CV (PDF)](docs/CV_Mohamed_EL_AARAJ.pdf)**

- 🌐 Site web : [mohamedelaaraj.com](https://mohamedelaaraj.com)
- 💼 LinkedIn : [linkedin.com/in/mohamedelaaraj](https://www.linkedin.com/in/mohamedelaaraj/)
- 💻 GitHub : [github.com/mohamedelaaraj1](https://github.com/mohamedelaaraj1)
- ✉️ Email : [info@mohamedelaaraj.com](mailto:info@mohamedelaaraj.com)

---

## Licence

Distribué sous licence MIT. Voir [LICENSE](LICENSE) pour le texte complet.
