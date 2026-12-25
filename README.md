# JobBoard : architecture microservices

Module AWD, année universitaire 2026-2027.

**Membres de l'équipe :** À COMPLÉTER

## Contenu

| Travail | Où le trouver |
|---|---|
| Prosit 2 : dossier de conception et présentation | [`livrables/`](livrables) |
| Atelier 1 : serveur Eureka et clients | [Partie 1](#atelier-1--eureka) |
| Atelier 2 : observabilité avec Actuator | [Partie 2](#atelier-2--observabilité) |
| Atelier 6 : API Gateway, Swagger et Postman | [Partie 3](#atelier-6--api-gateway) |
| Atelier 3 : communication synchrone avec OpenFeign | [Partie 4](#atelier-3--communication-synchrone) |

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

## Lancer le projet

1. Démarrer MySQL (XAMPP), puis importer `job/database/job_db.sql` la première fois. La base `candidature_db` est créée automatiquement.
2. Lancer chaque service dans son propre terminal PowerShell, depuis son dossier et dans cet ordre :

| Ordre | Dossier | Commande |
|---|---|---|
| 1 | `eureka` | `mvn spring-boot:run` |
| 2 | `candidat` | `mvn spring-boot:run` |
| 3 | `job` | `mvn spring-boot:run` |
| 4 | `canditature` | `mvn spring-boot:run` |
| 5 | `meeting` | `npm install`, puis `npm start` |
| 6 | `notification` | `python -m pip install -r requirements.txt`, puis `python -m app.main` |
| 7 | `gateway` | `mvn spring-boot:run` |

3. Ouvrir http://localhost:8761. Un service peut apparaître DOWN pendant les 30 premières secondes. La Gateway a aussi besoin d'un court délai pour connaître les services.
4. Appeler les services par la Gateway, par exemple http://localhost:8088/candidat/1.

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

Collection Postman : [Atelier_API_Gateway.postman_collection.json](documentation/postman/Atelier_API_Gateway.postman_collection.json). Elle contient 8 requêtes, au moins une par microservice, qui passent toutes par la Gateway. Ses 12 vérifications réussissent.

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

## Tests

| Service | Commande | Tests |
|---|---|---|
| `eureka` | `mvn test` | 1 |
| `gateway` | `mvn test` | 11 |
| `candidat` | `mvn test` | 10 |
| `job` | `mvn test` | 8 |
| `canditature` | `mvn test` | 13 |
| `meeting` | `npm test` | 7 |
| `notification` | `python -m pip install -r requirements-dev.txt`, puis `python -m pytest` | 7 |

Les tests ne nécessitent ni MySQL ni Eureka.
