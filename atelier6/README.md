# Atelier 6 : API Gateway (contenu)

| Dossier | Rôle | Port |
|---|---|---|
| eureka-server | Serveur de découverte | 8761 |
| candidat | Microservice Candidat | 8082 (2e instance : 8083) |
| job | Microservice Job | 8081 |
| gateway | API Gateway | 8085 |
| postman | Collection Postman | - |

## Ordre de lancement
1. eureka-server
2. candidat (8082), puis une 2e instance avec `--server.port=8083`
3. job
4. gateway

Chaque dossier est un projet Maven indépendant : `mvn clean install` puis `mvn spring-boot:run`
(ou lancer la classe main depuis l'IDE).

## Tests
- Eureka : http://localhost:8761/
- Via la Gateway : http://localhost:8085/candidat/1 et http://localhost:8085/jobs/1
- Swagger unifié : http://localhost:8085/swagger-ui.html

Les réponses aux questions sont dans REPONSES.md. Les captures (logs Q3, Swagger) restent à faire.
