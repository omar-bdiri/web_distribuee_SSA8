# Atelier RabbitMQ : communication asynchrone

**Réalisé par :** Syrine (syrineg12)
**Date des tests :** 25/12/2026

## Objectif

Quand le microservice **Job** crée une offre, le microservice **Candidat** est prévenu par un message, sans que Job attende Candidat.

```text
Job  ──dépose──►  jobQueue (RabbitMQ)  ──livre──►  Candidat
producteur             file                      consommateur
```

## Ce qui a été ajouté

Dossier de base : `backend/backend/microservices/`

| Service | Fichier | Rôle |
|---|---|---|
| Job et Candidat | `pom.xml` | Dépendance `spring-boot-starter-amqp` |
| Job et Candidat | `application.properties` | Connexion à RabbitMQ (`localhost:5672`) |
| Candidat | `config/RabbitMQConfig.java` | Crée la file durable `jobQueue` |
| Candidat | `consumer/JobConsumer.java` | Reçoit les messages avec `@RabbitListener` |
| Job | `producer/JobProducer.java` | Envoie avec `rabbitTemplate.convertAndSend` |
| Job | `service/JobService.java` | Enregistre l'offre, puis envoie le message |

Si RabbitMQ est arrêté, `JobProducer` écrit un avertissement dans les logs : l'offre est créée, mais la notification est perdue. Ce cas est prévu dans le code ; il n'a pas été testé ici.

## Lancer

1. RabbitMQ :

   ```powershell
   docker run -d --name rabbitmq -p 5672:5672 -p 15672:15672 rabbitmq:4-management
   ```

2. MySQL, puis Eureka (8761).
3. **Candidat** (8081), qui crée la file.
4. **Job** (8082).

Pour chaque service Java : `mvn spring-boot:run`. Interface de RabbitMQ : <http://localhost:15672> (`guest` / `guest`).

## Tests réalisés

| Test | Action | Résultat obtenu | Preuve |
|---|---|---|---|
| 1 | Candidat allumé, création de « Developpeur Java » | 201, message envoyé par Job et reçu par Candidat | Captures 1 à 4 |
| 2 | Candidat arrêté, création de « Developpeur Angular » | Le message attend dans la file : `Ready = 1` | Capture 5 |
| 3 | Candidat relancé | Le message en attente est reçu au démarrage | Log ci-dessous |

### Test 1 : Candidat est allumé

L'offre est créée :

![Offre créée, code 201](captures/01-offre-creee-201.png)

Job enregistre l'offre (`insert into job`), puis envoie le message :

![Job envoie le message](captures/02-job-producteur.png)

Candidat reçoit le message :

![Candidat reçoit la notification](captures/03-candidat-consommateur.png)

La file `jobQueue` est vide, car Candidat lit les messages tout de suite :

![jobQueue avec Ready = 0](captures/04-jobqueue-ready-0.png)

### Test 2 : Candidat est arrêté

Job fonctionne sans Candidat, et le message attend dans la file :

![jobQueue avec Ready = 1](captures/05-candidat-arrete-ready-1.png)

### Test 3 : Candidat est relancé

Le message envoyé pendant l'arrêt est livré au démarrage (extrait du log de Candidat) :

```text
2026-12-25T15:20:13.424+01:00  INFO 31492 --- [candidat] CachingConnectionFactory : Created new connection: [delegate=amqp://guest@127.0.0.1:5672/]
====================================
NOUVELLE NOTIFICATION
Nouvelle offre disponible : Developpeur Angular
====================================
2026-12-25T15:20:13.877+01:00  INFO 31492 --- [candidat] CandidatApplication : Started CandidatApplication in 13.497 seconds
```

(lignes raccourcies pour la lecture)

## Conclusion

| | OpenFeign (chapitre 6) | RabbitMQ (chapitre 7) |
|---|---|---|
| Type | Synchrone | Asynchrone |
| L'appelant attend ? | Oui | Non |
| Si l'autre service est arrêté | Erreur 503 | Le message attend dans la file |
| À utiliser pour | Obtenir une réponse | Annoncer un fait |

RabbitMQ ne remplace pas OpenFeign : on choisit selon que l'on a besoin d'une réponse ou non.
