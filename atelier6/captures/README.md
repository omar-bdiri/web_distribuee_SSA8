# Captures - Atelier 6 : API Gateway

Tests réalisés avec la Gateway sur le port 8080 et deux instances de Candidat (8081 et 8091).

## Eureka : GATEWAY et deux instances de CANDIDAT
![Eureka](1-eureka-dashboard.png)

## Partie 4 : portail Swagger unifié
![Swagger Candidat](2-swagger-candidat.png)
![Swagger Job](3-swagger-job.png)

## Question 2.b : Round Robin (algorithme par défaut)
Les ports 8091 et 8081 alternent régulièrement.
![Round Robin](4-round-robin.png)

## Question 3 : Random, appliqué uniquement à CANDIDAT
L'ordre est irrégulier : une même instance est parfois choisie plusieurs fois de suite.
![Random](5-random.png)

## Partie 4 : tests Postman via la Gateway
Quatre requêtes envoyées sur le port 8080 (Candidat et Job) : 4 réussies, 0 échec.
![Postman](6-postman.png)
