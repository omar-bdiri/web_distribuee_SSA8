# JobBoard : application complète

Le site Symfony et les microservices, lancés ensemble avec Docker.

## Lancer

Il faut seulement Docker Desktop, démarré, avec environ 4 Go de mémoire. Depuis ce dossier :

```powershell
docker compose up -d --wait
```

Quand la commande est terminée, ouvrir http://localhost:8000. La première fois, Docker télécharge et construit tout : cela prend plusieurs minutes.

| Action | Commande |
|---|---|
| Arrêter (les offres et les candidatures sont conservées) | `docker compose down` |
| Relancer après une modification du code | `docker compose up -d --build --wait` |
| Voir l'état des conteneurs | `docker compose ps` |
| Repartir des données de départ (**efface les données**) | `docker compose down -v` |

## Comptes de démonstration

Le mot de passe est `password`.

| Compte | Rôle | Pages |
|---|---|---|
| `candidate@jobboard.local` | Candidat | Postuler, voir ses candidatures |
| `recruiter@jobboard.local` | Recruteur | Voir et créer des offres |
| `admin@jobboard.local` | Administrateur | Tableau de bord, état des microservices |

`ahmed` et `amine` restent disponibles pour tester l'API avec Postman. Ces comptes et les secrets du projet servent uniquement à la démonstration locale.

## Fonctionnement

```text
Navigateur -> Site Symfony -> Gateway -> Candidat, Job, Candidature...
                   |             |
                   +-> Keycloak <+
```

- Le site n'a plus de base de données : il lit et écrit tout par la Gateway.
- La connexion passe par Keycloak. Le token reste dans la session, côté serveur, et il est renouvelé automatiquement.
- Un visiteur voit les offres sans se connecter : le site utilise alors son propre token, sans aucun rôle.
- Une candidature passe par Candidature, qui interroge Candidat et Job avec OpenFeign.
- Une nouvelle offre envoie un message RabbitMQ à Candidat.
- Si un service est arrêté, le site affiche une page claire.

## Contenu

| Dossier | Rôle | Adresse |
|---|---|---|
| `frontend/` | Site Symfony 6.4 | http://localhost:8000 |
| `backend/backend/microservices/gateway` | API Gateway et Swagger | http://localhost:8088/swagger-ui.html |
| `backend/backend/microservices/eureka` | Annuaire des services | http://localhost:8761 |
| `backend/backend/microservices/candidat` | Candidats (H2) | 8081 |
| `backend/backend/microservices/job` | Offres (MySQL) | 8082 |
| `backend/backend/microservices/meeting` | Entretiens, squelette Node.js | 8083 |
| `backend/backend/microservices/notification` | Notifications, squelette Python | 8084 |
| `backend/backend/microservices/canditature` | Candidatures (MySQL) | 8085 |
| `keycloak/` | Utilisateurs et rôles | http://localhost:8089 |

RabbitMQ : http://localhost:15672 (`guest` / `guest`). MySQL : port 3307.

## Différences avec le site Symfony de départ

Le service Job ne connaît ni l'entreprise, ni le lieu, ni le type de contrat, ni le télétravail : une offre a un titre, une description, une catégorie et une date. Le recruteur voit donc toutes les offres, et non celles d'une entreprise.

## Limites

- Les candidats sont dans une base en mémoire : ceux ajoutés par l'API disparaissent quand Candidat redémarre. Les trois candidats de démonstration reviennent toujours.
- Seuls la Gateway et Candidat vérifient le token.
- Le site n'a pas de page d'inscription.
