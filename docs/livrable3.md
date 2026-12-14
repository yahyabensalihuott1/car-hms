# CAR-HMS — Livrable 3 : Infrastructure et système complet

---

## 1. Page couverture

| | |
| --- | --- |
| **Équipe** | Groupe 15 |
| **Produit** | CAR-HMS — Système de gestion des événements de randonnée du club Cairn |
| **Livrable** | Livrable 3 : Infrastructure et système complet |
| **Cours** | SEG 3502 — Projet de l'automne 2026 |
| **Professeur** | Kalonji Kalala |
| **Date** | _À compléter_ |

| Membre | Nom d'utilisateur GitHub | Numéro d'étudiant |
| --- | --- | --- |
| Yahya Bensalih | `yahyabensalihuott1` | 300331169 |
| Mohamed Nefsi | `mnefsi` | 300305042 |

---

## 2. Résumé

Ce document justifie l'architecture du système complet CAR-HMS : couches et adaptateurs d'infrastructure, mécanismes qui satisfont les attributs de qualité, déploiement par Docker Compose et conception de l'expérience utilisateur. Il s'adresse au professeur, aux correcteurs et à l'équipe de maintenance. L'application (Angular, Spring Boot, PostgreSQL) exécute tous les cas d'utilisation de bout en bout ; les 13 contrats Cucumber réussissent toujours, et la fonctionnalité bonus « Carte de randonnée » est implémentée (section 10).

---

## 3. Description de l'équipe et des rôles

| Membre | Tâches pour ce livrable | % du travail | Heures |
| --- | --- | --- | --- |
| Yahya Bensalih | Infrastructure du backend (persistance, sécurité, adaptateurs Web, services externes, planificateur), Docker Compose, README ; publication du code dans le dépôt | 50 % | _À compléter_ |
| Mohamed Nefsi | Conception de l'expérience utilisateur (maquette filaire, storyboards), frontend, document du livrable, vidéo de démonstration | 50 % | _À compléter_ |

Le travail a été réparti également. Comme Yahya Bensalih publie le code dans le dépôt, la plupart des commits sont à son nom ; l'historique ne reflète donc pas à lui seul la contribution de Mohamed Nefsi.

---

## 4. Hypothèses

### 4.1 Hypothèses générales

1. **Attributs de qualité.** Ils sont repris de la section 2.2 du document d'exigences CAR-Req-01, telle que résumée au livrable 1, et de l'énoncé : authentification et autorisation, consultation sans connexion limitée aux randonnées ouvertes, stockage sûr des mots de passe, confidentialité des informations des randonneurs, et fonctionnement malgré l'indisponibilité d'un service externe.
2. **Technologies.** Frontend Angular 20 (TypeScript) ; backend Kotlin 1.9 et Spring Boot 3.3 (Java 21) ; base de données PostgreSQL 16 ; Spring Security pour l'identité ; Leaflet 1.9 et OpenStreetMap pour la carte (bonus).
3. **Services externes gratuits.**
   - Météo : Open-Meteo, sans clé.
   - Courriel : SMTP. Docker Compose fournit Mailpit, un serveur SMTP de test avec une interface Web ; en production, il suffit de configurer un autre serveur SMTP.
   - Sentiers : API ArcGIS de la CCN, couche « Paths and Trails », segments du parc de la Gatineau.
4. **Consultation et enregistrement sans connexion.** Sans connexion, seules les opérations suivantes sont permises :
   - la liste des randonnées ouvertes et complètes, et le détail d'une telle randonnée ;
   - l'enregistrement d'un membre avec un code d'invitation : c'est le seul moyen d'obtenir un compte ;
   - la connexion.
5. **Comptes.**
   - Le compte administrateur et dix codes d'invitation sont créés au premier démarrage (H2 et H4 du livrable 1).
   - L'administrateur n'a pas de profil de randonneur : il ne s'inscrit pas aux randonnées.
   - Enregistrer une certification accorde le rôle ORGANIZER. L'organisateur doit se reconnecter pour que sa session reçoive ce rôle.
6. **Traduction des données de la CCN (couche anticorruption).**
   - Un sentier regroupe les segments de même nom (nom français, sinon anglais) ; les segments sans nom (« N/A ») sont ignorés.
   - La randonnée est permise si un segment porte HIKING = Y.
   - La difficulté du sentier est la plus élevée de ses segments : Easy → facile, Difficult → difficile, Most Difficult → très difficile, Unknown → modéré.
   - La saison est « été » si un segment est Summer, « hiver » si tous les segments sont Winter, sinon « toute l'année ».
   - Le point de départ est le premier point du tracé (H20).
   - Les points à moins de 15 m du précédent sont retirés pour alléger le tracé.
7. **Réplication des sentiers.** Le fichier `src/main/resources/ncc/gatineau-park-trails.geojson` est une réplication des données de la CCN du 13 décembre 2026. Il est utilisé seulement si l'API de la CCN est injoignable lors d'une synchronisation, pour qu'un premier démarrage sans réseau fonctionne quand même.
8. **Seuils météo (H21).** Neige si au moins 0,2 cm est prévu ; pluie si au moins 0,5 mm de pluie (ou 1 mm de précipitations totales) est prévu pour la date de la randonnée.
9. **Planificateur (H23).** Fermeture des randonnées échues chaque minute ; rappels chaque jour à 8 h pour les randonnées du lendemain ; réessai des courriels non envoyés toutes les 5 minutes (H22) ; synchronisation des sentiers au démarrage et chaque nuit. Fuseau horaire : America/Toronto.
10. **Schéma de la base de données.** Il est généré par Hibernate (`ddl-auto: update`) à partir des entités JPA. Un outil de migration (Flyway) serait ajouté avant une mise en production.
11. **Données de démonstration.** Des randonneurs, une randonnée complète, une randonnée du lendemain et une randonnée dont la date limite tombe 5 minutes après le démarrage sont créés par les commandes de la couche application (désactivable : `DEMO_DATA=false`).

### 4.2 Modifications du domaine et de la couche application

| Modification | Justification |
| --- | --- |
| `GeoPoint` (noyau partagé) ; `Hike.meetingPoint` et `effectiveMeetingPoint` ; règle « point de rencontre à au plus 10 km du départ » ; `HikeFactory`, `HikeFacade` et `HikeCreateDto` reçoivent le point de rencontre | Bonus « Carte de randonnée » (section 10). La règle de distance évite un point de rencontre sans rapport avec le sentier. |
| `Trail.route` (tracé) et `Trail.refresh(...)` ; `TrailFacade.importTrail` (ajout ou mise à jour par identifiant CCN), `allTrails` ; événements `TrailImported` et `TrailRefreshed` ; `TrailRepository.findByNccId` et `findAll` | Synchronisation de la copie locale avec la CCN (H18) et affichage du tracé. |
| Port `TrailCatalogService` dans `application.services` ; commande `SynchronizeTrails` | Les données de la CCN viennent d'un service externe déclaré dans la couche application et implémenté dans l'infrastructure. |
| Saison « hiver » = novembre à avril (au lieu de décembre à mars) | Conformité à l'hypothèse H13 du livrable 1. |
| `EligibilityPolicy` refuse l'organisateur de la randonnée (`HikeOffering.organizerId`) ; nouveau scénario dans `sign_up_for_hike.feature` | Hypothèse H9 du livrable 1, absente du livrable 2. |
| `HikeFacadeImpl.createHike` exige une date limite postérieure à la création | Hypothèse H11 du livrable 1. |
| `NotificationRepository.findUnsent`, `NotificationFacade.unsentNotifications` ; un courriel non envoyé ne fait plus échouer la commande | H22 : la panne du courriel ne bloque pas le système, et les courriels sont réessayés. |
| Nouvelles commandes : `AuthenticateUser` (Se connecter), `GenerateTrailUsageReport`, `RunScheduledTasks`, `BrowseTrails`, `ConsultHikers`, `ManageInvitationCodes` ; `BrowseHikes.getHikeDetails` et `listHikesOrganizedBy` | Cas d'utilisation non réalisés au livrable 2 (connexion, rapport) et requêtes nécessaires à l'interface. Les contrôleurs n'appellent que des commandes. |
| Service de domaine `TrailUsageReportBuilder` et objet-valeur `HikeUsageRecord` (sous-domaine Rapports) | Calcul du rapport (H24), avec des valeurs nulles quand le sentier choisi n'a aucune randonnée dans la période (scénario 4a). |
| Façades : `allHikes`, `allHikers`, `registrationsOfHiker`, `activeRegistrations`, `countWaitlisted`, `getAccount`, `findAccountByEmail`, `issueInvitationCode`, `invitationCodes` ; dépôts : `findAll` et `findByHiker` | Lectures nécessaires aux nouvelles requêtes. |
| `UseCaseOutcome.lastRefusalReason()` | Les commandes gardent leurs signatures (null ou false en cas de refus) ; l'adaptateur Web affiche la raison donnée par le domaine (exigée par les scénarios alternatifs « le système indique la raison »). |
| Contrats : 5 scénarios ajoutés (point de rencontre et règle H9) et type de paramètre `{coordonnee}` | Le contrat `createHike` est mis à jour pour le bonus. Le type `{double}` de Cucumber suit la langue du contrat (virgule décimale en français). |
| Build : Java 21, dépôt Maven Central pour les plugins Gradle | Version LTS utilisée par les images Docker et le workflow CI. |

---

## 5. Justification architecturale

### 5.1 Architecture propre

Le code suit la conception des livrables 1 et 2 : trois couches dont les dépendances pointent vers le domaine. Les couches domaine et application ne contiennent aucune annotation ni classe de Spring, de JPA ou d'une bibliothèque Web.

```mermaid
flowchart TB
    subgraph FE["Frontend Angular (frontend/)"]
        PAGES["Pages par rôle<br/>(randonnées, inscriptions, création, administration)"]
        CORE["ApiService · AuthService · roleGuard"]
        MAPPORT["MapAdapter (port de cartographie)"]
        LEAFLET["LeafletMapAdapter<br/>(Leaflet + OpenStreetMap)"]
        PAGES --> CORE
        PAGES --> MAPPORT
        LEAFLET -. implémente .-> MAPPORT
    end

    subgraph INFRA["Couche infrastructure (seg3x02.carhms.infrastructure)"]
        WEB["web : contrôleurs REST"]
        SEC["security : Spring Security"]
        SCHED["scheduling : planificateur"]
        PERS["persistence : entités JPA, adaptateurs de dépôts, fabriques"]
        EXT["services : Open-Meteo, SMTP, CCN (ArcGIS), BCrypt"]
        CONF["config : racine de composition<br/>(injection, transactions, horloge)"]
    end

    subgraph APP["Couche application (seg3x02.carhms.application)"]
        UC["usecases : interfaces des commandes<br/>+ implementation"]
        PORTS["services : EmailService, WeatherService,<br/>TrailCatalogService, PasswordHasher"]
        DTO["dtos"]
    end

    subgraph DOM["Couche domaine (seg3x02.carhms.domain)"]
        FAC["façades des 8 sous-domaines"]
        MODEL["agrégats, entités, objets-valeurs,<br/>services de domaine, événements"]
        REPO["interfaces : fabriques, dépôts,<br/>DomainEventEmitter"]
    end

    CORE -- "HTTP/JSON (REST)" --> WEB
    WEB --> UC
    SEC --> UC
    SCHED --> UC
    UC --> FAC
    UC --> PORTS
    FAC --> MODEL
    FAC --> REPO
    PERS -. implémente .-> REPO
    EXT -. implémente .-> PORTS
    CONF -. instancie et injecte .-> UC
    CONF -. instancie et injecte .-> FAC
```

| Principe | Où on le voit dans le code |
| --- | --- |
| La structure du code suit la conception | Un paquetage par sous-domaine (`domain/hike`, `domain/registration`…) ; une implémentation par commande (`application/usecases/implementation`) ; des adaptateurs regroupés par rôle (`infrastructure/web`, `persistence`, `services`…). |
| Domaine et application indépendants de l'infrastructure | Ils n'importent ni `org.springframework`, ni `jakarta.persistence`. Le modèle JPA (`persistence/entities`) est distinct du modèle du domaine ; les adaptateurs (`JpaHikeRepository`…) traduisent dans les deux sens. Les 77 scénarios des contrats s'exécutent sans Spring ni base de données, avec les stubs du livrable 2 restés dans `src/test`. |
| Dépendances inversées | Le domaine déclare les interfaces des fabriques, des dépôts et de `DomainEventEmitter` ; la couche application déclare les ports des services externes. L'infrastructure les implémente (`UuidHikeFactory`, `JpaRegistrationRepository`, `OpenMeteoWeatherService`, `SmtpEmailService`, `NccTrailCatalogService`…). |
| Dépendances injectées | `ApplicationConfig` est la racine de composition : elle instancie les façades et les commandes et leur injecte les implémentations par constructeur. Le seul endroit qui connaît les classes concrètes, c'est la configuration. |
| Contrôleurs limités aux commandes | Les contrôleurs (`web/Controllers.kt`) n'injectent que des interfaces de `application.usecases`. Même l'authentification passe par la commande `AuthenticateUser`, pas par un dépôt. |
| Transactions sans annoter l'application | Un `TransactionInterceptor` est appliqué par mandataire (proxy) à chaque bean `*UseCase` : une exécution de commande correspond à une transaction. |

### 5.2 Attributs de qualité

| Attribut de qualité | Mécanisme dans l'architecture |
| --- | --- |
| **Authentification** | Spring Security avec authentification par courriel et mot de passe (`POST /api/auth/login`) et session côté serveur. Le témoin `JSESSIONID` est `HttpOnly` et `SameSite=Lax`, et expire après 60 minutes. L'identifiant de session est renouvelé à la connexion (contre la fixation de session). En cas d'échec, le message ne précise pas lequel des deux identifiants est faux (scénario 2a). Se déconnecter invalide la session. |
| **Autorisation par rôle** | Trois niveaux de défense : (1) le frontend n'affiche que les menus du rôle, et des gardes de routes (`roleGuard`) bloquent l'accès aux pages ; (2) `SecurityConfig` filtre les URL par rôle (`/api/admin/**` : ADMINISTRATOR ; `POST /api/hikes` : ORGANIZER ; `/api/me/**` : HIKER ; sans session : 401, mauvais rôle : 403) ; (3) les commandes vérifient la règle métier exacte (organisateur de *cette* randonnée, propriétaire de *cette* inscription ou de *ce* profil, administrateur). L'identifiant de l'utilisateur vient toujours de la session, jamais du corps de la requête. |
| **Consultation sans connexion** | Seuls `GET /api/hikes` et `GET /api/hikes/{id}` sont publics, et le détail d'une randonnée non ouverte ni complète est refusé à un visiteur. Toutes les autres routes `/api/**` exigent une session (sauf la connexion et l'enregistrement par code d'invitation). |
| **Stockage sûr des mots de passe** | Hachage BCrypt (`BCryptPasswordHasher`, port `PasswordHasher`). Le mot de passe en clair ne traverse jamais le domaine (objet-valeur `PasswordHash`), et le hachage n'est jamais renvoyé au client. Le mot de passe doit avoir au moins 8 caractères. |
| **Confidentialité des informations des randonneurs** | Le profil complet (adresse, date de naissance, personne-ressource) n'est visible que par le randonneur lui-même et les administrateurs (`ConsultHikers.getHikerProfile`). La liste des participants, avec les téléphones d'urgence, est réservée à l'organisateur de la randonnée et aux administrateurs. Les listes publiques ne montrent que le nom de l'organisateur et le nombre de places. L'historique du cycle de vie (auteurs, motifs) est caché aux visiteurs. |
| **Protection contre les requêtes forgées (CSRF)** | Jeton CSRF dans le témoin `XSRF-TOKEN`, renvoyé par Angular dans l'en-tête `X-XSRF-TOKEN` pour toute requête qui modifie des données. Le frontend et l'API ont la même origine (relais nginx), ce qui évite d'ouvrir le CORS. |
| **Indisponibilité du service météo** | `OpenMeteoWeatherService` a des délais d'expiration courts (4 s). Toute erreur est interceptée par `SendHikeReminderImpl` : le rappel part sans avertissement météo (scénario 2a), et le contrat `send_hike_reminders` le vérifie. Démonstration : `WEATHER_BASE_URL=http://meteo-injoignable.invalid`. |
| **Indisponibilité du service de courriel** | Chaque courriel est d'abord consigné (agrégat `Notification`). Si l'envoi SMTP échoue, la commande réussit quand même : la notification reste non envoyée, et le planificateur la réessaie toutes les 5 minutes (H22). |
| **Indisponibilité de la CCN** | Les sentiers sont copiés localement (H18) : créer une randonnée ne dépend jamais de l'API de la CCN. Si la synchronisation échoue, la copie existante est conservée ; au premier démarrage, la réplication livrée avec l'application est utilisée. |
| **Cohérence et concurrence** | Une transaction par commande. Les agrégats (`Hike`, `Registration`…) protègent leurs invariants. La capacité et la liste d'attente sont calculées à partir des inscriptions enregistrées. |
| **Traçabilité** | L'historique du cycle de vie de chaque randonnée (transition, heure, auteur ou « Système », motif) est persistant. Les événements de domaine sont journalisés et publiés (`SpringDomainEventEmitter`). |
| **Testabilité et maintenabilité** | Les ports et adaptateurs permettent de tester le domaine et l'application avec des stubs (`./gradlew test`, workflow GitHub Actions). Changer de fournisseur (météo, courriel, cartes, base de données) ne modifie qu'un adaptateur. |

### 5.3 Concurrence et déploiement

**Style choisi : application monopage (SPA) avec client riche, et API REST sans rendu côté serveur.**

- **Justification.**
  - Le cahier des charges impose Angular, un cadriciel conçu pour les applications monopages.
  - L'interface est très interactive : carte, filtres, fenêtres de confirmation, vues différentes selon le rôle. Le navigateur gère l'affichage, et le serveur n'échange que du JSON, ce qui le rend plus léger.
  - L'API REST sépare clairement l'interface des commandes de l'application : un autre client, par exemple mobile, pourrait réutiliser les mêmes commandes.
  - Le style REST convient à des opérations de type requête-réponse. Les seuls traitements asynchrones (fermeture, rappels, réessai des courriels) sont internes au backend et gérés par le planificateur ; une messagerie (MoM) n'était donc pas nécessaire.
- **Concurrence dans le backend.**
  - Chaque requête HTTP est traitée par un fil de Tomcat, dans sa propre transaction.
  - Le planificateur s'exécute sur un fil séparé et appelle les mêmes commandes, avec les mêmes règles et les mêmes transactions.
  - Les sessions sont stockées en mémoire. Pour plusieurs instances du backend, on ajouterait Spring Session (stockage partagé).

**Diagramme de déploiement (Docker Compose)**

```mermaid
flowchart LR
    USER(["Navigateur<br/>(Angular chargé depuis nginx)"])

    subgraph HOST["Hôte Docker — docker compose up"]
        direction LR
        FRONT["frontend<br/>nginx 1.27 :80<br/>(port hôte 4200)<br/>fichiers Angular + relais /api"]
        BACK["backend<br/>Spring Boot :8080<br/>(Java 21)"]
        DB[("db<br/>PostgreSQL 16 :5432<br/>volume db-data")]
        MAIL["mailpit<br/>SMTP :1025<br/>interface Web :8025"]
    end

    METEO["Open-Meteo<br/>api.open-meteo.com"]
    CCN["CCN — ArcGIS<br/>services2.arcgis.com"]
    OSM["Tuiles OpenStreetMap<br/>tile.openstreetmap.org"]

    USER -- "HTTP :4200 (pages, /api/…)" --> FRONT
    FRONT -- "HTTP /api → backend:8080" --> BACK
    BACK -- "JDBC" --> DB
    BACK -- "SMTP" --> MAIL
    USER -- "HTTP :8025 (consulter les courriels)" --> MAIL
    BACK -- "HTTPS (prévisions)" --> METEO
    BACK -- "HTTPS (sentiers, GeoJSON)" --> CCN
    USER -- "HTTPS (tuiles de carte)" --> OSM
```

| Conteneur | Image | Rôle | Communication |
| --- | --- | --- | --- |
| `frontend` | construite par `frontend/Dockerfile` (Node 22 → nginx) | Sert l'application Angular et relaie `/api/` vers le backend (même origine pour les témoins de session et CSRF) | Reçoit le navigateur (port 4200) ; HTTP vers `backend:8080` |
| `backend` | construite par `Dockerfile` (Gradle → JRE 21, utilisateur non privilégié) | API REST, sécurité, planificateur, adaptateurs | JDBC vers `db`, SMTP vers `mailpit`, HTTPS vers Open-Meteo et la CCN |
| `db` | `postgres:16-alpine` | Persistance (volume `db-data`) | Accessible seulement sur le réseau interne de Compose |
| `mailpit` | `axllent/mailpit` | Serveur SMTP de test ; interface Web des courriels envoyés | SMTP 1025 (interne), interface 8025 |

Le backend attend que PostgreSQL soit prêt (`healthcheck` et `depends_on: service_healthy`). La configuration (URL de la base, du SMTP et des services externes) est passée par variables d'environnement.

---

## 6. Conception de l'expérience utilisateur

### 6.1 Maquette filaire

La maquette montre le gabarit commun et la disposition des trois écrans principaux. Elle est dessinée en SVG ; les numéros orange renvoient à la légende sous chaque écran.

![Maquette filaire](images/maquette-filaire.svg)

Principes retenus :
- la navigation change selon le rôle ;
- toute action importante demande une confirmation avec un récapitulatif (s'inscrire, annuler une inscription, annuler une randonnée avec son motif) ;
- chaque refus affiche la raison donnée par le domaine ;
- les statuts et les difficultés sont distingués par des badges ;
- la mise en page s'adapte aux écrans étroits (grilles fluides).

### 6.2 Storyboards

Les storyboards sont composés de captures de l'application réelle, prises pendant un parcours automatisé.

**Se connecter**

![Storyboard Se connecter](images/storyboards/storyboard-connexion.png)

**Se déconnecter**

![Storyboard Se déconnecter](images/storyboards/storyboard-deconnexion.png)

**Créer une randonnée**

![Storyboard Créer une randonnée](images/storyboards/storyboard-creer-randonnee.png)

**S'inscrire à une randonnée**

![Storyboard S'inscrire à une randonnée](images/storyboards/storyboard-sinscrire.png)

---

## 7. Déclaration relative à l'IA générative

L'équipe déclare son usage selon les recommandations de <https://llm-guidelines.org/guidelines/declare-usage/>.

| Élément | Description |
| --- | --- |
| **Outil** | Claude (Anthropic), modèle Claude Opus 5.5, utilisé dans l'application claude.ai en décembre 2026, en mode agent (écriture de fichiers, exécution de commandes, navigateur sans affichage). |
| **Parties concernées** | Couche infrastructure du backend (`infrastructure/**`) ; ajouts aux couches domaine et application décrits à la section 4.2 ; frontend Angular (`frontend/src/**`) ; `Dockerfile`, `frontend/Dockerfile`, `frontend/nginx.conf`, `docker-compose.yml` ; `README.md` ; première version de ce document, des diagrammes Mermaid, de la maquette filaire (SVG) et des storyboards. |
| **Tâches effectuées** | Génération du code à partir des livrables 1 et 2 et de l'énoncé ; repérage des champs du jeu de données de la CCN ; débogage (par exemple, l'analyse des nombres décimaux par Cucumber en français) ; rédaction de scripts de vérification ; captures d'écran automatisées pour les storyboards. |
| **Méthode de vérification** | (1) `./gradlew test` : 13 contrats, 77 scénarios réussis. (2) Un script de 49 vérifications de l'API, exécuté contre la pile Docker Compose (nginx, backend, PostgreSQL, Mailpit), couvre tous les cas d'utilisation, les refus et les règles de sécurité (401 et 403). (3) Un parcours automatisé dans un navigateur réel couvre la connexion, la déconnexion, la création et l'inscription. (4) Les courriels ont été vérifiés dans Mailpit, avec et sans avertissement météo. (5) L'équipe a relu le code et le document. _(À ajuster par l'équipe selon sa relecture réelle.)_ |
| **Responsabilité** | L'équipe reste responsable de l'ensemble du livrable. |

---

## 8. Démonstration

**Vidéo de démonstration :** _À compléter (lien YouTube, OneDrive ou Google Drive)._

Plan proposé (environ 10 minutes) :

| Temps | Contenu |
| --- | --- |
| 0:00 | `docker compose up --build`, conteneurs, URL (application, Mailpit) |
| 0:45 | Visiteur : parcourir les randonnées, filtres, détail avec carte (bonus) ; accès refusé à une page protégée |
| 1:45 | Enregistrer un randonneur avec `CAIRN-2026-0005` ; refus du même code ; mineur avec tuteur |
| 3:00 | Se connecter (refus, puis succès) ; randonnées adaptées à mon niveau ; s'inscrire (récapitulatif, confirmation) ; courriel dans Mailpit |
| 4:00 | Zoé s'inscrit à une randonnée complète → liste d'attente ; Léa annule → Zoé promue (courriel) ; mettre à jour son profil ; se déconnecter |
| 5:15 | Organisateur : créer une randonnée (sentier, carte, point de rencontre) ; refus hors saison ; participants ; annuler une randonnée avec motif (courriels) |
| 6:45 | Administrateur : modifier adhésion et niveau ; enregistrer une certification ; rapport d'utilisation des sentiers ; codes d'invitation |
| 8:00 | Planificateur : « Fermer maintenant » et fermeture automatique (historique « Système ») ; envoyer les rappels avec avertissement météo |
| 9:00 | Panne météo (`WEATHER_BASE_URL=http://meteo-injoignable.invalid`) : le rappel part sans avertissement |
| 9:45 | `./gradlew test` (contrats) et workflow GitHub Actions |

---

## 9. Références

1. K. Kalala, *Système de gestion des événements de randonnée du Cairn (CAR-HMS) : document des exigences initiales*, CAR-Req-01, SEG 3502, Université d'Ottawa, 2026.
2. SEG 3502, automne 2026 — énoncés des livrables 1, 2 et 3 ; documents des livrables 1 et 2 du groupe 15.
3. SEG3102Fall2026, `auction-system-spring-mvc` (exemple d'infrastructure, de persistance et de sécurité). <https://github.com/SEG3102-Fall2026/auction-system-spring-mvc>
4. R. C. Martin, *Clean Architecture: A Craftsman's Guide to Software Structure and Design*, Prentice Hall, 2017.
5. E. Evans, *Domain-Driven Design*, Addison-Wesley, 2003 ; V. Vernon, *Implementing Domain-Driven Design*, Addison-Wesley, 2013.
6. Spring, *Spring Security Reference* (authentification, CSRF pour les applications monopages). <https://docs.spring.io/spring-security/reference/>
7. Angular, *HttpClient — XSRF protection*. <https://angular.dev/best-practices/security>
8. Commission de la capitale nationale, *Paths and Trails* (ArcGIS FeatureServer). <https://services2.arcgis.com/WLyMuW006nKOfa5Z/ArcGIS/rest/services/NCC_Paths_and_Trails/FeatureServer/1>
9. Open-Meteo, *Weather Forecast API*. <https://open-meteo.com/en/docs>
10. Leaflet <https://leafletjs.com> ; OpenStreetMap, politique d'utilisation des tuiles <https://operations.osmfoundation.org/policies/tiles/>.
11. Mailpit <https://mailpit.axllent.org> ; Docker, *Compose file reference* <https://docs.docker.com/reference/compose-file/>.
12. LLM Guidelines, *Declare usage*. <https://llm-guidelines.org/guidelines/declare-usage/>

---

## 10. Fonctionnalité bonus : Carte de randonnée

**Exigences :**
- le tracé d'un sentier est affiché sur une carte quand le sentier est présenté ;
- l'organisateur choisit le point de rencontre sur la carte en créant une randonnée ;
- les autres utilisateurs voient le point de rencontre et le tracé.

| Modification de conception | Justification |
| --- | --- |
| Objet-valeur `GeoPoint` dans le noyau partagé | Concept commun aux sentiers (tracé) et aux randonnées (point de rencontre). Il valide les coordonnées et calcule les distances. |
| `Hike.meetingPoint` (facultatif) et `effectiveMeetingPoint` ; invariant « au plus 10 km du départ du sentier » | Le point de rencontre appartient à l'agrégat Randonnée. Sans choix de l'organisateur, c'est le départ du sentier : les randonnées existantes restent valides. |
| `HikeCreateDto`, `HikeFactory` et `HikeFacade.createHike` reçoivent le point de rencontre ; `HikeDetailsDto` le renvoie avec le tracé | La couche application transporte le choix de l'organisateur jusqu'au domaine. |
| Contrat `create_hike.feature` : 4 scénarios (point choisi, point par défaut, coordonnées invalides, trop loin) | Exigé par l'énoncé ; le comportement est vérifié avant toute infrastructure. |
| `Trail.route` et import du tracé par `NccTrailCatalogService` | Le tracé provient des mêmes données de la CCN que le reste du sentier et est conservé dans la copie locale (aucun appel à la CCN à l'affichage). |
| Port `MapAdapter` (frontend) et adaptateur `LeafletMapAdapter` (Leaflet + tuiles OpenStreetMap), fourni dans `app.config.ts` | Le service de cartographie est hors des couches domaine et application. Les composants (`TrailMapComponent`) n'utilisent que le port : changer de fournisseur ne demande qu'un nouvel adaptateur et une ligne de configuration. |
| Composant `TrailMapComponent` : tracé, marqueur D (départ), marqueur R (rencontre) ; sélection par clic en mode création | Utilisé dans le détail d'une randonnée (tous les utilisateurs) et dans la création (organisateur). |

Écrans : le détail d'une randonnée avec la carte (storyboard « S'inscrire », écran 1) et le choix du point de rencontre (storyboard « Créer une randonnée », écrans 2 et 3).

## Annexe — Exécutions du workflow CI

| Exécution | Lien |
| --- | --- |
| Contrats après les changements du livrable 3 | _À compléter : lien vers l'exécution_ |
