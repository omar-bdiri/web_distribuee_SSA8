# Atelier n°6 : Implémentation « API Gateway » (AWD 2026-2027)

## Partie 1 : Projet Gateway
Projet Spring Boot avec les starters **Gateway** et **Eureka Discovery Client**
(voir `gateway/pom.xml`). Annotation `@EnableDiscoveryClient` sur la classe main
(`@EnableEurekaClient` n'existe plus dans les versions récentes de Spring Cloud).
Vérification : http://localhost:8761/ (la Gateway apparaît comme instance GATEWAY).

## Partie 2 : Configuration statique
Route = Predicate(s) + Filter(s) + URI. Deux méthodes équivalentes :
1. Classe de configuration : bean `RouteLocator` avec `.route("Candidat", r -> r.path("/candidat/**").uri("http://localhost:8082"))`
2. `application.properties` : `spring.cloud.gateway.routes[n].id / uri / predicates[0]=Path=/candidat/**`

Pour tester la version statique, remplacer `lb://candidat` par `http://localhost:8082`
et `lb://job` par `http://localhost:8081` dans `gateway/src/main/resources/application.properties`.

## Partie 3 : Configuration dynamique (Eureka)
Les URI deviennent `lb://candidat` et `lb://job` : la Gateway interroge Eureka et
répartit la charge entre les instances disponibles.

### Question 2.b : algorithme de load balancing par défaut
Avec deux instances de Candidat (ports 8082 et 8083), les requêtes
`GET http://localhost:8085/candidat/1` alternent régulièrement entre les deux instances
(8082, 8083, 8082, 8083…). Le champ `servedByPort` de la réponse et les logs DEBUG
(`org.springframework.cloud.loadbalancer`) le montrent.
**Réponse : Round Robin**, algorithme par défaut de Spring Cloud LoadBalancer.

### Question 3 : autres algorithmes, puis Random pour Candidat uniquement
Autres stratégies : Round Robin, Random, Weighted Response Time et Zone Avoidance
(ces deux dernières héritées de Netflix Ribbon), ainsi que d'autres stratégies
(ex. basée sur les zones, sticky session) via `ServiceInstanceListSupplier`.

Mise en œuvre :
- `@LoadBalancerClient(name = "candidat", configuration = CandidatLoadBalancerConfig.class)` sur la classe main
- `CandidatLoadBalancerConfig` (sans `@Configuration`) déclare un bean `RandomLoadBalancer`

Test : envoyer 10 requêtes sur `/candidat/1`. L'ordre des ports n'est plus régulier
(ex. 8082, 8082, 8083, 8082, 8083, 8083…). Le service Job reste en Round Robin.
> À joindre au rendu : capture des logs de la console de la Gateway.

### Statique ou dynamique ?
| Approche | Caractéristiques |
|---|---|
| Dynamique `lb://candidat` | Utilise Eureka, pas d'URL à connaître, load balancing, scalabilité. Inconvénients : dépendance à Eureka, temps de découverte initial. |
| Statique `http://localhost:8082` | Simple et rapide, fonctionne sans Eureka. Inconvénient : si IP/port change, la Gateway ne trouve plus le service. |

## Partie 4 : Documentation et tests
- springdoc-openapi-starter-webmvc-ui dans Candidat et Job, `@Tag`, `@Operation`, `@ApiResponse` sur les contrôleurs
- Docs par MS : http://localhost:8082/swagger-ui.html et http://localhost:8081/swagger-ui.html
- Portail unifié via la Gateway (webflux-ui + `RewritePath`) : http://localhost:8085/swagger-ui.html
  > À joindre au rendu : capture du portail avec Candidat et Job dans la liste déroulante.
- Postman : `postman/Atelier_API_Gateway.postman_collection.json`
  (à importer, exécuter, puis réexporter en .json pour le rendu)

## Bonus : Circuit Breaker
Décommenter la dépendance resilience4j dans `gateway/pom.xml` et la ligne `CircuitBreaker`
dans `application.properties`. Arrêter toutes les instances de Candidat, envoyer plusieurs requêtes :
le circuit passe à OPEN et `/fallback/candidat` répond « Service Candidat temporairement indisponible ».
