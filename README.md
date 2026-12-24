# Prosit 2 : JobBoard, du backend monolithique aux microservices

Module AWD, année universitaire 2026-2027.

## Livrables du prosit

| Livrable | Fichier |
|---|---|
| Dossier de conception | [PDF](livrables/Prosit2_Dossier_Conception.pdf), [Word](livrables/Prosit2_Dossier_Conception.docx) |
| Support de présentation | [PowerPoint](livrables/Prosit2_Presentation.pptx) |

| Travail demandé | Section du dossier |
|---|---|
| 1. Mots-clés | 1 |
| 2. Problématique | 2 |
| 3. Contraintes et attentes des acteurs | 3 |
| 4. Diagnostic du monolithe, avec preuves | 4 |
| 5. Cartographie du domaine | 5 |
| 6. Liste des microservices | 6 |
| 7. Schéma de l'architecture cible | 7 |
| Journal d'équipe | 8 |

## Code source

Le prosit ne demande pas d'implémentation. Le code et les schémas de `documentation/diagrams` proviennent de la correction fournie dans le cours. Corrections apportées : les URI de `candidat` (`/mic1` remplacé par `/api`, comme dans sa documentation), les tests de `candidat` et `job`, et la commande de test de `meeting`.

| Service | Technologie | Port | État |
|---|---|---|---|
| `candidat` | Spring Boot, H2 | 8081 | API complète |
| `job` | Spring Boot, MySQL | 8082 | API complète |
| `canditature` | Spring Boot | 8085 | Squelette (`hello`) |
| `meeting` | Node.js, Express | 8083 | Squelette (`hello`) |
| `notification` | Python, FastAPI | 8084 | Squelette (`hello`) |

La Gateway, Eureka, le Config Server, RabbitMQ et Keycloak font partie de l'architecture cible. Ils ne sont pas encore développés.

Le dossier propose quelques choix différents de ceux de la correction, par exemple MySQL au lieu de H2 pour `candidat`. Ils y sont justifiés.

## Lancer les tests

Depuis `backend/backend/microservices` :

| Service | Commande |
|---|---|
| `candidat`, `job`, `canditature` | `mvn test` |
| `meeting` | `npm ci`, puis `npm test` |
| `notification` | `pip install -r requirements-dev.txt`, puis `python -m pytest` |
