# JobBoard : architecture microservices

Module AWD, année universitaire 2026-2027.

**Membres de l'équipe :** À COMPLÉTER

## Contenu

| Travail | Où le trouver |
|---|---|
| Documentation complète du projet | [`livrables/Documentation_JobBoard.pdf`](livrables/Documentation_JobBoard.pdf) |
| Présentation du projet | [`livrables/Presentation_JobBoard.pptx`](livrables/Presentation_JobBoard.pptx) |
| Prosit 2 : dossier de conception et présentation | [`livrables/`](livrables) |
| Atelier 1 : serveur Eureka et clients | [Partie 1](#atelier-1--eureka) |
| Atelier 2 : observabilité avec Actuator | [Partie 2](#atelier-2--observabilité) |
| Atelier 6 : API Gateway, Swagger et Postman | [Partie 3](#atelier-6--api-gateway) |
| Atelier 3 : communication synchrone avec OpenFeign | [Partie 4](#atelier-3--communication-synchrone) |
| Atelier RabbitMQ : communication asynchrone | [Partie 5](#atelier-rabbitmq--communication-asynchrone) |
| Ateliers Keycloak : sécurité de Candidat et de la Gateway | [Partie 6](#ateliers-keycloak--sécurité) |
| Ateliers Docker et Docker Compose | [Partie 7](#ateliers-docker) |

Le code de départ et les schémas de `documentation/diagrams` proviennent de la correction fournie dans le cours.

## Microservices

Dossier : `backend/backend/microservices`

| Service | Technologie | Port | Nom dans Eureka | Santé | Informations |
|---|---|---|---|---|---|
| `eureka` | Spring Boot 3.5 | 8761 | (serveur) | | |
| `gateway` | Spring Cloud Gateway | 8088 | GATEWAY | `/actuator/health` | `/actuator/info` |
| `candidat` | Spring Boot, H2 | 8081 | CANDIDAT | `/actuator/health` | `/actuator/info` |
| `job` | Spring Boot, MySQL | 8082 | JOB | `/actuator/health` | `/actuator/info` |
| `canditature` | Spring Boot, MySQL | 8085 | CANDITATURE | `/actuator/health` | `/actuator/info` |
| `meeting` | Node.js, Express | 8083 | MEETING | `/health` | `/info` |
| `notification` | Python, FastAPI | 8084 | NOTIFICATION | `/health` | `/info` |

`meeting` et `notification` n'ont pas encore de logique métier.

**Port de la Gateway :** l'atelier 6 et l'atelier 3 demandent tous les deux le port 8085. `canditature` l'utilise maintenant et la Gateway est passée sur 8088. Le port 8080, prévu dans le dossier de conception, est déjà occupé sur notre machine.

## Lancer le projet avec Docker Compose

Une seule commande démarre les 7 services, MySQL, RabbitMQ et Keycloak. Rien d'autre à installer ou à importer.

1. Construire le `.jar` des cinq services Spring (`eureka`, `gateway`, `candidat`, `job`, `canditature`) avec `mvn clean package`, ou dans IntelliJ : panneau Maven, puis `clean` et `package`.
2. Depuis la racine du projet :

```powershell
docker compose up --build -d
```

3. Attendre environ deux minutes, puis ouvrir http://localhost:8761.
4. Pour tout arrêter (les données de MySQL sont conservées) :

```powershell
docker compose down
```

Il faut environ 4 Go de mémoire pour Docker. MySQL est publié sur le port 3307, pour ne pas gêner XAMPP.

## Lancer le projet sans Docker Compose

1. Démarrer MySQL (XAMPP), puis importer `job/database/job_db.sql` la première fois. La base `candidature_db` est créée automatiquement.
2. Démarrer RabbitMQ, installé sous Windows (`rabbitmq-service start`) ou avec Docker :

```powershell
docker run -d --name rabbitmq -p 5672:5672 -p 15672:15672 rabbitmq:4-management
```

3. Démarrer Keycloak depuis la racine du projet. Le realm, les clients, les rôles et les utilisateurs sont importés automatiquement :

```powershell
docker run -d --name keycloak -p 8089:8080 -e KC_BOOTSTRAP_ADMIN_USERNAME=admin -e KC_BOOTSTRAP_ADMIN_PASSWORD=admin -v "${PWD}/keycloak:/opt/keycloak/data/import:ro" quay.io/keycloak/keycloak:26.4 start-dev --import-realm
```

4. Lancer chaque service dans son propre terminal PowerShell, depuis son dossier et dans cet ordre :

| Ordre | Dossier | Commande |
|---|---|---|
| 1 | `eureka` | `mvn spring-boot:run` |
| 2 | `candidat` | `mvn spring-boot:run` |
| 3 | `job` | `mvn spring-boot:run` |
| 4 | `canditature` | `mvn spring-boot:run` |
| 5 | `meeting` | `npm install`, puis `npm start` |
| 6 | `notification` | `python -m pip install -r requirements.txt`, puis `python -m app.main` |
| 7 | `gateway` | `mvn spring-boot:run` |

5. Ouvrir http://localhost:8761. Un service peut apparaître DOWN pendant les 30 premières secondes. La Gateway a aussi besoin d'un court délai pour connaître les services.
6. Appeler les services par la Gateway, par exemple http://localhost:8088/candidat/1, avec un [token Keycloak](#obtenir-un-token).

Si Windows bloque les bibliothèques Python, `notification` se lance avec Docker (voir son [README](backend/backend/microservices/notification/README.md)).

**Deuxième instance d'un service :**

| Service | Commande PowerShell |
|---|---|
| `candidat` | `mvn spring-boot:run "-Dspring-boot.run.arguments=--server.port=8091"` |
| `job` | `mvn spring-boot:run "-Dspring-boot.run.arguments=--server.port=8092"` |
| `meeting` | `$env:PORT=8093; npm start` |
| `notification` | `$env:PORT=8094; python -m app.main` |

## Atelier 1 : Eureka

Le serveur vient de démarrer, aucun service n'est enregistré :

![Dashboard Eureka vide](documentation/captures/01-eureka-vide.png)

Tous les services sont enregistrés, avec deux instances de CANDIDAT, MEETING et NOTIFICATION :

![Dashboard Eureka avec tous les services](documentation/captures/02-eureka-tous-les-services.png)

## Atelier 2 : observabilité

### Panne de la base de données

MySQL fonctionne, JOB est UP :

![Santé de Job, UP](documentation/captures/03-job-health-up.png)

MySQL est arrêté. Le composant `db` passe DOWN, donc tout le service passe DOWN :

![Santé de Job, DOWN](documentation/captures/06-job-health-down.png)

Eureka a reçu le nouveau statut après 29 secondes :

![Job DOWN dans Eureka](documentation/captures/07-eureka-job-down.png)

Après le redémarrage de MySQL, JOB est repassé UP dans Eureka sans relancer le service.

Dans `job`, le délai de connexion à la base est réduit à 3 secondes (30 par défaut), pour que `/actuator/health` réponde rapidement pendant la panne.

### Informations des services

![Informations de Candidat](documentation/captures/04-candidat-info.png)

![Informations de Meeting](documentation/captures/05-meeting-info.png)

### Question sur les métriques

Mesures relevées sur Candidat après 10 appels à `/api/candidates` et un appel à un candidat inexistant (404) :

| Question | Réponse |
|---|---|
| Nombre de requêtes traitées (`COUNT`) | 13 |
| Durée de la requête la plus lente (`MAX`) | 0,73 seconde |
| Avec `?tag=status:200` | Seulement les requêtes réussies : `COUNT` = 13, `MAX` = 0,73 seconde |
| Avec `?tag=uri:/api/candidates` | Seulement cette ressource : `COUNT` = 10 |

Les deux premiers totaux sont égaux par coïncidence. Le filtre retire la requête en 404, mais la lecture précédente de la métrique a ajouté une requête réussie, car les appels à `/actuator` sont aussi comptés.

`MAX` concerne une période récente et non toute la vie du service : il redescend quand il n'y a plus de requêtes.

## Atelier 6 : API Gateway

La Gateway est le point d'entrée unique : le client ne connaît que http://localhost:8088.

![Gateway enregistrée dans Eureka](documentation/captures/08-eureka-gateway.png)

Cette capture date de l'atelier 6 : la Gateway était sur 8085 et Candidature sur 8086.

### Routes

| Chemin sur la Gateway | Microservice | Chemin reçu par le service |
|---|---|---|
| `/candidat/**` | CANDIDAT | `/api/candidates/**` |
| `/jobs/**` | JOB | `/api/jobs/**` |
| `/api/candidates/**`, `/api/addresses/**` | CANDIDAT | inchangé |
| `/api/jobs/**`, `/api/categories/**` | JOB | inchangé |
| `/mic3/candidature/**` | CANDITATURE | inchangé |
| `/api/meetings/**` | MEETING | inchangé |
| `/api/notifications/**` | NOTIFICATION | inchangé |

Le filtre `RewritePath` relie les chemins de l'atelier (`/candidat`, `/jobs`) aux chemins réels des services.

### Configurations statique et dynamique (parties 2 et 3)

Le profil Spring choisit la configuration :

| Profil | Configuration | Méthode | Fichier |
|---|---|---|---|
| `static-java` | Statique (`http://localhost:8081`) | 1, classe Java | `StaticRoutesConfig.java` |
| `static` | Statique | 2, properties | `application-static.properties` |
| `dynamic-java` | Dynamique (`lb://candidat`) | 1, classe Java | `DynamicRoutesConfig.java` |
| `dynamic` (par défaut) | Dynamique | 2, properties | `application-dynamic.properties` |

```powershell
mvn spring-boot:run "-Dspring-boot.run.profiles=static"
```

Seul le profil `dynamic` contient les routes de tous les services. Les autres se limitent à Candidat et Job.

### Question 2.b : algorithme par défaut

**Round Robin.** Test : 12 requêtes `GET /candidat/1`, avec deux instances de Candidat (8081 et 8091) et les profils `dynamic,round-robin`, qui laissent Candidat sur l'algorithme par défaut. Les deux ports alternent à chaque requête :

`8081 8091 8081 8091 8081 8091 8081 8091 8081 8091 8081 8091`

![Logs Round Robin](documentation/captures/11-round-robin.png)

Logs : [round-robin-candidat.txt](documentation/logs/round-robin-candidat.txt)

### Question 3 : autres algorithmes et Random

| Algorithme | Principe | Disponibilité |
|---|---|---|
| Round Robin | Chaque instance à son tour | Par défaut dans Spring Cloud LoadBalancer |
| Random | Une instance au hasard | `RandomLoadBalancer` |
| Weighted | Les instances de poids plus élevé reçoivent plus de requêtes | Option de Spring Cloud LoadBalancer |
| Zone | Préfère les instances de la même zone | Option de Spring Cloud LoadBalancer |
| Weighted Response Time | Favorise les instances les plus rapides | Netflix Ribbon (ancien) |
| Zone Avoidance | Évite les zones en difficulté | Netflix Ribbon (ancien) |

Random est appliqué à Candidat seulement, avec `LoadBalancerConfig` et `CandidatLoadBalancerConfig`. Avec le même test et le profil par défaut, l'ordre n'est plus régulier :

`8081 8091 8091 8081 8091 8091 8081 8081 8091 8091 8091 8091`

![Logs Random](documentation/captures/12-random.png)

Logs : [random-candidat.txt](documentation/logs/random-candidat.txt)

Avec cette configuration, Job est resté en Round Robin (8082, 8092, 8082, 8092...).

`CandidatLoadBalancerConfig` n'a pas l'annotation `@Configuration` du squelette de l'atelier. Avec elle, Spring chargerait la classe pour toute l'application et Random ne serait plus limité à Candidat.

Chaque instance de Candidat a sa propre base H2 en mémoire. Les données de démonstration (`data.sql`) sont les mêmes partout, mais un candidat créé par `POST` n'existe que dans l'instance qui a reçu la requête. Une base partagée réglerait ce problème.

### Documentation et tests (partie 4)

Portail Swagger unifié : http://localhost:8088/swagger-ui.html. La liste en haut à droite permet de choisir Candidat, Job, Meeting ou Notification.

![Swagger de Candidat par la Gateway](documentation/captures/09-swagger-candidat.png)

![Swagger de Job par la Gateway](documentation/captures/10-swagger-job.png)

Collection Postman : [JobBoard.postman_collection.json](documentation/postman/JobBoard.postman_collection.json). Le dossier « Services par la Gateway » contient 8 requêtes, au moins une par microservice. Depuis l'ajout de Keycloak, il faut d'abord exécuter le dossier « Tokens ».

Les captures et les mesures de cette partie datent d'avant la sécurité : les mêmes appels demandent maintenant un token.

### Bonus : Circuit Breaker

Test : les deux instances de Candidat sont arrêtées, puis 12 requêtes sont envoyées.

| Requêtes | État du circuit | Temps de réponse |
|---|---|---|
| 1 à 5 | CLOSED, puis OPEN après la 5e | environ 2 secondes |
| 6 à 12 | OPEN, Candidat n'est plus appelé | moins de 0,03 seconde |

Pendant la panne, la Gateway donne la réponse de repli et Job continue de fonctionner :

![Réponse de repli](documentation/captures/13-fallback.png)

![Circuit OPEN](documentation/captures/14-circuit-open.png)

Après le redémarrage de Candidat, le circuit est repassé à CLOSED sans relancer la Gateway.

La réponse de repli a le statut 200 pour un `GET`, comme dans l'atelier, et 503 pour les autres méthodes, car une création non faite ne doit pas sembler réussie.

## Atelier 3 : communication synchrone

Candidature permet à un candidat de postuler à une offre. Le service stocke seulement `candidateId` et `jobId`. Il lit le candidat et l'offre avec OpenFeign, en retrouvant CANDIDAT et JOB par leur nom dans Eureka, sans URL ni port dans le code.

```mermaid
sequenceDiagram
    actor U as Client
    participant A as candidature :8085
    participant C as candidat
    participant J as job
    participant D as MySQL (candidature_db)
    U->>A: POST /mic3/candidature/applications
    A->>C: GET http://CANDIDAT/mic1/candidates/1
    C-->>A: candidat (ou 404)
    A->>J: GET http://JOB/api/jobs/1
    J-->>A: offre (ou 404)
    A->>D: INSERT application
    A-->>U: 201 Created
```

![CANDIDAT, JOB et CANDITATURE dans Eureka](documentation/captures/15-eureka-openfeign.png)

### API

| Méthode | URL | Description |
|---|---|---|
| GET | `/mic3/candidature/candidat/{id}` | Démonstration : lire un candidat avec Feign |
| GET | `/mic3/candidature/applications` | Liste, filtres facultatifs `candidateId` et `jobId` |
| GET | `/mic3/candidature/applications/{id}` | Une candidature avec le candidat et l'offre (2 appels Feign) |
| POST | `/mic3/candidature/applications` | Postuler |
| PUT | `/mic3/candidature/applications/{id}` | Modifier la motivation ou la date |
| DELETE | `/mic3/candidature/applications/{id}` | Retirer une candidature |

Exemple de corps pour `POST` (sans `applicationDate`, la date du jour est utilisée) :

```json
{ "candidateId": 1, "jobId": 1, "motivation": "Je souhaite rejoindre une équipe Spring Cloud." }
```

### Règles et erreurs

| Situation | Réponse |
|---|---|
| Règles 1 et 2 : candidat ou offre introuvable | 404 |
| Règle 3 : offre fermée | 409 |
| Règle 4 : deuxième candidature à la même offre | 409 |
| Règle 5 : date dans le futur, ou champ obligatoire absent | 400 |
| Service arrêté ou absent d'Eureka | 503 |
| Réponse JSON illisible pour le DTO | 502 |

La règle 4 est aussi garantie par une contrainte d'unicité dans la base.

### Tests réalisés

| N° | Scénario | Résultat | Preuve |
|---|---|---|---|
| 1 | Postuler avec un candidat et une offre existants | 201 | [réponse](documentation/logs/scenario-1-creation-201.txt) |
| 2 | Postuler une deuxième fois | 409 | [réponse](documentation/logs/scenario-2-doublon-409.txt) |
| 3 | Fermer l'offre, puis postuler | 409 | [réponse](documentation/logs/scenario-3-job-ferme-409.txt) |
| 4 | `candidateId` inexistant | 404 | [réponse](documentation/logs/scenario-4-candidat-inconnu-404.txt) |
| 5 | Candidat arrêté et retiré d'Eureka | 503 | [réponse](documentation/logs/scenario-5-candidat-arrete-503.txt) |
| 6 | Appels Feign dans la console | visibles | [logs](documentation/logs/scenario-6-appels-feign.txt) |

Création réussie :

![POST 201](documentation/captures/16-post-201.png)

Deuxième candidature refusée :

![POST 409](documentation/captures/17-post-409.png)

Appels Feign dans la console :

![Appels Feign](documentation/captures/18-appels-feign.png)

### Bonus

- **Deux instances de Candidat :** 10 appels à `/mic3/candidature/candidat/1` ont donné 5 requêtes sur 8081 et 5 sur 8091 (Round Robin), d'après `/actuator/metrics` de chaque instance.
- **Resilience4j et fallback :** si Job est arrêté, une candidature reste lisible, avec l'offre marquée « momentanément indisponible ». Postuler renvoie 503, car on ne peut pas vérifier que l'offre est ouverte.
- **ErrorDecoder :** `RemoteErrorDecoder` transforme `FeignException.NotFound` en `RemoteNotFoundException`, avec le message « Candidat introuvable » ou « Job introuvable ».

Candidat répond aux mêmes requêtes sur `/api/...` et sur `/mic1/...`, le chemin utilisé dans l'atelier.

## Atelier RabbitMQ : communication asynchrone

Quand une offre est créée, Job publie un message dans RabbitMQ. Candidat le lit et affiche une notification dans sa console. Job n'attend pas Candidat et ne l'appelle jamais directement.

```mermaid
sequenceDiagram
    actor U as Client
    participant J as job (Producer)
    participant R as RabbitMQ (jobQueue)
    participant C as candidat (Consumer)
    U->>J: POST /api/jobs
    J->>J: enregistre l'offre dans MySQL
    J->>R: "Nouvelle offre disponible : ..."
    J-->>U: 201 Created
    R->>C: message, dès que Candidat est disponible
    C->>C: affiche la notification
```

| Élément | Fichier |
|---|---|
| Déclaration de la queue durable `jobQueue` | `candidat/.../config/RabbitMQConfig.java` |
| Consommateur (`@RabbitListener`) | `candidat/.../consumer/JobConsumer.java` |
| Producteur (`RabbitTemplate`) | `job/.../producer/JobProducer.java` |
| Envoi après la sauvegarde | méthode `create()` de `JobService.java` |

Candidat déclare la queue, donc il doit démarrer avant Job la première fois. Le producteur passe par l'exchange par défaut : le message arrive dans la queue qui porte le nom de la clé de routage, `jobQueue`.

### Tests réalisés

**1. Les deux services sont démarrés.** `POST http://localhost:8082/api/jobs` :

```json
{
  "name": "Développeur Java",
  "description": "Développement de microservices",
  "available": true,
  "date": "2026-11-16",
  "categoryId": 1
}
```

Réponse 201, puis la notification s'affiche dans Candidat :

![Consoles de Job et de Candidat](documentation/captures/22-console-notification.png)

Le message a déjà été traité, il n'y a donc plus rien en attente dans la queue :

![Queue dans l'interface RabbitMQ](documentation/captures/19-rabbitmq-queue-consommateur.png)

**2. Candidat est arrêté, puis deux offres sont créées.** Job répond 201 comme avant. Les deux messages attendent (`Ready` = 2) et la queue n'a plus de consommateur :

![Deux messages en attente](documentation/captures/20-rabbitmq-message-en-attente.png)

**3. Candidat est redémarré.** Il reçoit les deux messages et `Ready` revient à 0 :

![Messages reçus après le redémarrage](documentation/captures/21-rabbitmq-apres-redemarrage.png)

![Consoles après le redémarrage](documentation/captures/23-console-apres-redemarrage.png)

**4. RabbitMQ est arrêté.** L'offre est quand même créée (201) et Job écrit un avertissement dans ses logs. La notification de cette offre est perdue.

### Choix et limites

- `JobProducer` intercepte l'erreur de connexion, ce que l'atelier ne demande pas. Sans cela, une panne de RabbitMQ empêcherait de créer des offres.
- La santé de RabbitMQ n'est pas comptée dans `/actuator/health`. Sinon, sa panne ferait passer Job et Candidat DOWN dans Eureka alors qu'ils fonctionnent.
- L'enregistrement dans MySQL et l'envoi du message ne forment pas une seule transaction.
- Avec deux instances de Candidat, chaque message est lu par une seule des deux.

## Ateliers Keycloak : sécurité

Keycloak vérifie l'identité des utilisateurs et délivre un token JWT signé qui contient leurs rôles. La Gateway et Candidat vérifient ce token à chaque requête.

```mermaid
sequenceDiagram
    actor U as Client
    participant K as Keycloak :8089
    participant G as Gateway :8088
    participant C as Candidat :8081
    U->>K: identifiants
    K-->>U: token JWT avec les rôles
    U->>G: requête + Authorization: Bearer token
    G->>G: 1er contrôle : token valide, règle par URL
    G->>C: même requête, même token
    C->>C: 2e contrôle : token valide, règle par méthode
    C-->>U: réponse
```

### Configuration de Keycloak

Tout est dans [JobBoardKeycloack-realm.json](keycloak/JobBoardKeycloack-realm.json). Ce fichier contient des secrets et des mots de passe de démonstration, à ne pas utiliser ailleurs.

| Élément | Valeur |
|---|---|
| Realm | `JobBoardKeycloack` |
| Clients | `gateway` et `candidat-service` |
| Rôles de chaque client | `admin` et `user` |
| Utilisateurs | ahmed (`admin`) et amine (`user`) |

Client `gateway` :

![Configuration du client gateway](documentation/captures/24-keycloak-client-gateway.png)

Rôles du client :

![Rôles admin et user](documentation/captures/25-keycloak-roles.png)

Rôles d'ahmed :

![Rôles d'ahmed](documentation/captures/26-keycloak-ahmed.png)

Les deux ateliers utilisent deux noms de realm différents. Nous en gardons un seul, car le token accepté par la Gateway doit aussi être accepté par Candidat, donc venir du même émetteur (`issuer`).

### Règles

| Requête | Sans token | Token sans rôle | `user` | `admin` |
|---|---|---|---|---|
| Lire les candidats et les adresses | 401 | 403 | oui | oui |
| Modifier les candidats et les adresses | 401 | 403 | 403 | oui |
| Lire les offres et les catégories | 401 | oui | oui | oui |
| Modifier les offres et les catégories | 401 | 403 | 403 | oui |
| Autres services | 401 | oui | oui | oui |

Restent ouverts : la documentation Swagger, `/actuator/health` et `/actuator/info` sur la Gateway, et `/actuator/**` sur Candidat, comme dans l'atelier.

| Niveau | Fichier | Contrôle |
|---|---|---|
| Gateway | `gateway/.../config/SecurityConfig.java` | Token, puis rôle selon l'URL et la méthode HTTP |
| Candidat | `candidat/.../config/SecurityConfig.java` | Token |
| Candidat | `CandidateController` et `AddressController` | Rôle sur chaque méthode, avec `@PreAuthorize` |

Spring ne lit pas `resource_access` tout seul. Un convertisseur transforme donc chaque rôle du token : `admin` devient `ROLE_admin`.

### Obtenir un token

Avec la collection Postman : exécuter le dossier « Tokens ». Avec PowerShell :

```powershell
$token = (Invoke-RestMethod "http://localhost:8089/realms/JobBoardKeycloack/protocol/openid-connect/token" -Method Post -Body @{ grant_type="password"; client_id="gateway"; client_secret="demo-gateway-secret"; username="ahmed"; password="ahmed" }).access_token
```

```powershell
Invoke-RestMethod "http://localhost:8088/candidat" -Headers @{ Authorization = "Bearer $token" }
```

Un token est valable 5 minutes. Dans Swagger, il se colle dans la fenêtre du bouton « Authorize ».

### Tests réalisés

| N° | Requête | Token | Résultat |
|---|---|---|---|
| 1 | Lire les candidats par la Gateway | aucun | 401 |
| 2 | Lire les candidats directement sur Candidat | aucun | 401 |
| 3 | Lire les candidats | amine | 200 |
| 4 | Supprimer un candidat par la Gateway | amine | 403 |
| 5 | Supprimer un candidat directement sur Candidat | amine | 403 |
| 6 | Ajouter un candidat | ahmed | 201 |
| 7 | Supprimer un candidat | ahmed | 204 |
| 8 | Lire les candidats | compte de service, sans rôle | 403 |
| 9 | Lire une offre | compte de service, sans rôle | 200 |
| 10 | Lire un candidat à travers Candidature | amine | 200 |
| 11 | Même requête, directement sur Candidature | aucun | 401 |
| 12 | Créer une offre | ahmed | 201 |

Réponses complètes : [keycloak-tests.txt](documentation/logs/keycloak-tests.txt). Le dossier « Sécurité » de la collection Postman refait l'essentiel de ces tests.

![Réponses 401, 200 et 403](documentation/captures/27-keycloak-401-200-403.png)

![Tests avec les rôles](documentation/captures/28-keycloak-roles-tests.png)

Le compte de service s'obtient avec le type « Client Credentials ». L'atelier de la Gateway lit les candidats avec ce token, mais il n'a pas de rôle : après l'ajout des règles par rôle du cours, il reçoit 403. Il peut encore lire les offres, qui demandent seulement un token valide.

Rôle d'ahmed dans son token décodé :

```json
{
  "iss": "http://localhost:8089/realms/JobBoardKeycloack",
  "preferred_username": "ahmed",
  "resource_access": {
    "candidat-service": { "roles": ["admin"] },
    "gateway": { "roles": ["admin"] }
  }
}
```

Swagger par la Gateway, avec le bouton « Authorize » :

![Swagger avec Authorize](documentation/captures/29-swagger-authorize.png)

### Communication entre Candidature et Candidat

Candidat est maintenant protégé, donc les appels Feign de l'atelier 3 seraient refusés. `TokenRelayInterceptor` ajoute à chaque appel Feign le token de l'utilisateur qui a appelé Candidature. Si Candidat refuse ce token, Candidature renvoie 401 ou 403, et le circuit breaker ne compte pas ce refus comme une panne.

### Limite

Job, Candidature, Meeting et Notification ne vérifient pas eux-mêmes le token : ils sont protégés par la Gateway seulement. En production, leurs ports ne doivent pas être accessibles de l'extérieur.

## Ateliers Docker

### Un microservice dans un conteneur

Chaque service a son `Dockerfile`. Pour Candidat :

```dockerfile
FROM eclipse-temurin:17-jre
EXPOSE 8081
ADD target/candidat-0.0.1-SNAPSHOT.jar candidat.jar
ENTRYPOINT ["java", "-jar", "candidat.jar"]
```

Depuis le dossier `candidat`, après `mvn clean package` :

```powershell
docker build -t demo .
```

```powershell
docker run -d -p 8083:8081 --name demoContainer demo
```

http://localhost:8083/actuator/health et http://localhost:8083/swagger-ui.html répondent. La liste des candidats renvoie 401, car Candidat est protégé par Keycloak depuis l'atelier précédent.

### Toute l'application avec Docker Compose

| Fichier | Rôle |
|---|---|
| [docker-compose.yml](docker-compose.yml) | Construit les images et lance les 10 conteneurs |
| [docker-compose.hub.yml](docker-compose.hub.yml) | Même application sans `build`, avec les images de Docker Hub |
| [.env.example](.env.example) | Modèle pour indiquer son compte Docker Hub |

Les 10 conteneurs sont démarrés :

![Conteneurs et images](documentation/captures/30-docker-compose-ps.png)

Les services sont enregistrés dans Eureka :

![Eureka dans Docker](documentation/captures/31-eureka-docker.png)

Test : la collection Postman complète (20 requêtes, 24 vérifications) réussit avec l'application lancée par Docker Compose. Les messages RabbitMQ et les candidatures (201, puis 409 la deuxième fois) fonctionnent aussi.

Points à connaître :

- **Adresses :** dans un conteneur, `localhost` désigne le conteneur lui-même. Les services se joignent donc par leur nom (`eureka`, `mysqldb`, `rabbitmq`, `keycloak`), donné par des variables d'environnement. Les fichiers `application.properties` ne changent pas.
- **Keycloak :** les tokens contiennent l'adresse `localhost:8089`, utilisée par le client. Les services vérifient cet émetteur, mais lisent les clés sur `keycloak:8089`.
- **Ordre de démarrage :** `depends_on` avec `service_healthy` attend qu'Eureka, MySQL et RabbitMQ soient prêts, pas seulement démarrés.
- **Realm et base :** ils sont copiés dans les images `keycloak` et `mysqldb`. L'import manuel de l'étape 3 de l'atelier n'est donc pas nécessaire.
- **Config Server :** présent dans l'exemple de l'atelier, il n'existe pas dans ce projet.

### Docker Hub et KillerCoda

Cette partie demande un compte Docker Hub. **Elle reste à faire par l'équipe.** Ces images contiennent les mots de passe de démonstration.

1. Copier `.env.example` vers `.env` et y écrire le nom du compte.
2. Se connecter, reconstruire les images avec ce nom, puis les envoyer :

```powershell
docker login
```

```powershell
docker compose build
```

```powershell
docker compose push
```

3. Sur https://killercoda.com, ouvrir Playgrounds, puis Ubuntu. Y créer le fichier `docker-compose.hub.yml` avec le contenu de celui du projet, puis lancer :

```bash
export DOCKER_USER=votre_compte
docker compose -f docker-compose.hub.yml up -d
docker ps
```

4. Menu « Traffic / Ports », port 8761 : la page Eureka s'affiche. Si la machine manque de mémoire, lancer seulement une partie : `docker compose -f docker-compose.hub.yml up -d candidat gateway` (la Gateway démarre aussi Job et MySQL).

## Tests

| Service | Commande | Tests |
|---|---|---|
| `eureka` | `mvn test` | 1 |
| `gateway` | `mvn test` | 15 |
| `candidat` | `mvn test` | 17 |
| `job` | `mvn test` | 10 |
| `canditature` | `mvn test` | 15 |
| `meeting` | `npm test` | 7 |
| `notification` | `python -m pip install -r requirements-dev.txt`, puis `python -m pytest` | 7 |

Les tests ne nécessitent ni MySQL, ni Eureka, ni RabbitMQ, ni Keycloak.
