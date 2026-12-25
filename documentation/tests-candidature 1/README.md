# Tests de bout en bout du microservice candidature

**Script et tests réalisés par Syrine (syrineg12)**, le 25 décembre 2026, sur le code de la branche `Chapitre-6`.

Le script appelle l'API réelle de `candidature`, qui interroge `candidat` et `job` avec OpenFeign. Il vérifie les règles métier et les codes HTTP demandés dans l'atelier.

## Lancer les tests

1. Démarrer MySQL, `eureka`, `candidat`, `job` et `canditature`.
2. Attendre environ 30 secondes, puis lancer depuis ce dossier :

```powershell
powershell -ExecutionPolicy Bypass -File tests-candidature.ps1
```

Le script crée un candidat et une candidature de test. L'offre fermée pour le test 3 est rouverte ensuite.

## Résultats

| N° | Scénario | Attendu | Obtenu |
|---|---|---|---|
| 1 | Postuler avec un candidat et une offre existants | 201 | 201 |
| 2 | Postuler une deuxième fois à la même offre | 409 | 409 |
| 3 | Postuler à une offre fermée | 409 | 409 |
| 4 | Candidat inexistant | 404 | 404 |
| 5 | Date dans le futur | 400 | 400 |
| 6 | Motivation absente | 400 | 400 |
| 7 | Modifier la motivation (PUT) | 200 | 200 |
| 8 | Lire la candidature avec le candidat et l'offre (2 appels Feign) | 200 | 200 |

![Résultats des tests](resultats-tests.png)

Le cas d'un service arrêté (503) se teste à part, après avoir arrêté `candidat`, avec l'option `-Panne`.
