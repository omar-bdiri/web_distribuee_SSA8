# Atelier Observabilité avec Spring Boot Actuator

Équipe : web_distribuee_SSA8

## Santé de Job et panne de la base de données

MySQL disponible : le statut de Job est UP.

![Job UP](captures/1-job-health-up.png)

MySQL arrêté : le composant `db` passe DOWN, donc Job aussi.

![Job DOWN](captures/2-job-health-down.png)

Actuator transmet ce statut à Eureka : JOB apparaît DOWN dans le dashboard.

![JOB DOWN dans Eureka](captures/3-eureka-job-down.png)

## Informations de Candidat : /actuator/info

![Candidat info](captures/4-candidat-info.png)

## Métriques de Candidat : /actuator/metrics/http.server.requests

![Métriques](captures/5-candidat-metrics.png)

![Métriques, statut 200](captures/6-candidat-metrics-status-200.png)

**Réponse à la question :** Candidat a traité 10 requêtes HTTP (COUNT). La requête récente la plus lente a duré 0,312 seconde (MAX). Avec `?tag=status:200`, seules les requêtes ayant répondu 200 sont comptées : il y en avait 8 au moment de la mesure. L'écart vient du moment des deux mesures et non d'erreurs, car le seul statut enregistré est 200. Les appels à Actuator sont aussi comptés.

## Partie 5 : Meeting (Node.js / Express)

![Meeting health](captures/7-meeting-health.png)

![Meeting info](captures/8-meeting-info.png)

## Partie 5 : Notification (Python / FastAPI)

![Notification health](captures/9-notification-health.png)

![Notification info](captures/10-notification-info.png)

Les URL `healthCheckUrl` et `statusPageUrl` sont bien déclarées dans le registre Eureka.

![Registre Eureka](captures/11-notification-registre-eureka.png)
