# CAR-HMS — Système de gestion des événements de randonnée du Cairn

SEG 3502, automne 2026 — Groupe 15 (Yahya Bensalih, Mohamed Nefsi).

Application Web du club de randonnée Cairn : consulter les randonnées du parc de la Gatineau, s'inscrire (avec liste d'attente), créer et annuler des randonnées, gérer les randonneurs et produire un rapport d'utilisation des sentiers. Les sentiers proviennent des données ouvertes de la Commission de la capitale nationale (CCN).

| Livrable | Document |
| --- | --- |
| 1 — Domaine initial | branche `contracts` (PDF remis) |
| 2 — Domaine | [`docs/livrable2.md`](docs/livrable2.md) |
| 3 — Infrastructure et système complet | [`docs/livrable3.md`](docs/livrable3.md) |

## Démarrer l'application (Docker Compose)

Prérequis : [Docker Desktop](https://www.docker.com/products/docker-desktop/) (ou Docker Engine avec le plugin Compose).

```bash
docker compose up --build
```

La première construction prend quelques minutes (téléchargement de Gradle, des dépendances et des images). Ensuite :

| Service | Adresse |
| --- | --- |
| Application (frontend Angular) | <http://localhost:4200> |
| Courriels envoyés (Mailpit) | <http://localhost:8025> |
| API REST du backend | <http://localhost:8080/api/hikes> |

Conteneurs : `db` (PostgreSQL 16), `mailpit` (serveur SMTP de test), `backend` (Spring Boot), `frontend` (nginx, qui relaie `/api` au backend).

- Arrêter : `docker compose down`.
- Repartir de zéro (efface la base de données) : `docker compose down -v`, puis `docker compose up --build`.

## Comptes de test

Ils sont créés au premier démarrage (`DemoDataInitializer`) avec des randonnées et des inscriptions de démonstration.

| Rôle | Courriel | Mot de passe | Remarques |
| --- | --- | --- | --- |
| Administrateur | `admin@cairn.ca` | `Admin2026!` | gère les randonneurs, rapport, outils |
| Organisateur de randonnée | `organisateur@cairn.ca` | `Organisateur2026!` | Omar Haddad, certification de niveau « très difficile » ; aussi randonneur (expert) |
| Randonneur | `randonneur@cairn.ca` | `Randonneur2026!` | Léa Tremblay, niveau intermédiaire |
| Randonneur | `sam@cairn.ca` | `Randonneur2026!` | Sam Gagnon, niveau avancé |
| Randonneur | `zoe@cairn.ca` | `Randonneur2026!` | Zoé Roy, niveau avancé (pratique pour tester la liste d'attente) |

### Codes d'invitation pour enregistrer un randonneur

Codes disponibles (usage unique) : `CAIRN-2026-0005`, `CAIRN-2026-0006`, `CAIRN-2026-0007`, `CAIRN-2026-0008`, `CAIRN-2026-0009`, `CAIRN-2026-0010`.
Les codes `0001` à `0004` ont servi aux comptes de démonstration. Un administrateur peut en ajouter dans **Outils**.

## Planificateur : déclencher sans attendre

« Fermer une randonnée » et « Envoyer un rappel de randonnée » sont déclenchés par le planificateur interne (`infrastructure/scheduling/SchedulerJobs.kt`) :

- fermeture des randonnées dont la date limite est atteinte : **chaque minute** ;
- rappels des randonnées du lendemain : **chaque jour à 8 h** ;
- réessai des courriels non envoyés : toutes les 5 minutes ; synchronisation des sentiers de la CCN : chaque nuit à 3 h.

Pour tester sans attendre, connectez-vous en **administrateur** :

- **Outils** → « Fermer les randonnées dont la date limite est atteinte » et « Envoyer les rappels des randonnées de demain » ;
- sur la page d'une randonnée → **Fermer maintenant** (date limite atteinte) et **Envoyer les rappels** (sans attendre la veille à 8 h).

Données de démonstration utiles : « Sortie de demain matin » a lieu demain (rappels) ; la date limite de « Inscriptions bientôt fermées » est 5 minutes après le premier démarrage, et le planificateur la ferme ensuite tout seul (acteur « Système » dans l'historique). Les courriels apparaissent dans Mailpit.

API équivalente (session administrateur) : `POST /api/admin/scheduler/close-due-hikes`, `POST /api/admin/scheduler/send-due-reminders`, `POST /api/admin/hikes/{id}/close`, `POST /api/admin/hikes/{id}/send-reminders`.

## Simuler la panne du service météorologique

Le rappel est envoyé même si la météo est indisponible, sans avertissement. Pour le montrer, redémarrez le backend avec une adresse invalide :

```bash
# macOS / Linux
WEATHER_BASE_URL=http://meteo-injoignable.invalid docker compose up -d backend
# Windows PowerShell
$env:WEATHER_BASE_URL="http://meteo-injoignable.invalid"; docker compose up -d backend
```

Puis envoyez les rappels d'une randonnée (bouton **Envoyer les rappels**) : le courriel arrive dans Mailpit sans avertissement météo. Pour revenir à la normale : `docker compose up -d backend` dans un nouveau terminal (ou après `unset WEATHER_BASE_URL` / `Remove-Item Env:WEATHER_BASE_URL`).

De la même façon, `NCC_BASE_URL=http://ccn-injoignable.invalid` simule la panne de l'API de la CCN : la copie locale des sentiers continue d'être utilisée.

## Contrats (tests d'acceptation)

```bash
./gradlew test
```

Les 13 contrats Cucumber (77 scénarios) utilisent les stubs du livrable 2 (`src/test/kotlin/seg3x02/carhms/stubs`), sans base de données. Java 21 est requis. Le workflow GitHub Actions **Contrats Cucumber** (déclenchement manuel) exécute la même commande.

## Développement sans Docker

```bash
./gradlew bootRun                 # backend sur http://localhost:8080 (base H2 en mémoire)
cd frontend && npm install && npm start   # frontend sur http://localhost:4200 (relais /api vers 8080)
```

Sans serveur SMTP local, les courriels restent dans la file de réessai (journal du backend).

## Structure du dépôt

```
src/main/kotlin/seg3x02/carhms/
├── domain/                      # Couche domaine (aucune dépendance à Spring)
│   ├── common/                  #   noyau partagé, port DomainEventEmitter
│   └── hike, registration, hiker, trail, notification, weather, identity, reporting
├── application/                 # Couche application
│   ├── usecases/                #   interfaces des commandes (+ implementation/)
│   ├── dtos/                    #   DTO de requête et de réponse
│   └── services/                #   ports des services externes (courriel, météo, CCN, hachage)
└── infrastructure/              # Couche infrastructure (adaptateurs)
    ├── config/                  #   racine de composition (injection, transactions, horloge)
    ├── persistence/             #   entités JPA, dépôts Spring Data, adaptateurs des dépôts, fabriques
    ├── security/                #   Spring Security (session, BCrypt, CSRF, rôles)
    ├── services/                #   Open-Meteo, SMTP, CCN (ArcGIS), BCrypt
    ├── web/                     #   contrôleurs REST (appellent seulement les commandes)
    ├── scheduling/              #   planificateur
    └── bootstrap/               #   données initiales
frontend/                        # Application Angular (src/app/pages, core, map)
docs/                            # Documents des livrables
```
