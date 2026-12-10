# CAR-HMS — Livrable 2 : Domaine

---

## 1. Page couverture

| | |
| --- | --- |
| **Équipe** | Groupe 15 |
| **Produit** | CAR-HMS — Système de gestion des événements de randonnée du club Cairn |
| **Livrable** | Livrable 2 : Domaine |
| **Cours** | SEG 3502 — Projet de l'automne 2026 |
| **Professeur** | Kalonji Kalala |
| **Date** | 09/12/2026 |

| Membre | Nom d'utilisateur GitHub | Numéro d'étudiant |
| --- | --- | --- |
| Yahya Bensalih | `yahyabensalihuott1` | 300331169 |
| Mohamed Nefsi | `mnefsi` | 300305042 |

---

## 2. Sommaire exécutif

Ce document présente la conception tactique du domaine de CAR-HMS : le modèle du domaine de chaque sous-domaine (entités, objets-valeurs, agrégats) et la réalisation de chaque cas d'utilisation comme une collaboration d'objets du domaine. Il s'adresse au professeur, aux correcteurs et aux membres de l'équipe qui implémenteront l'infrastructure au livrable 3. Le code correspondant (domaine, implémentations des commandes, définitions d'étapes et stubs) se trouve dans le dépôt, et les 13 contrats Cucumber (72 scénarios) réussissent avec `./gradlew test`.

---

## 3. Description de l'équipe et des rôles

| Membre | Tâches pour ce livrable | % du travail |
| --- | --- | --- |
| Yahya Bensalih | Code : implémentation du modèle du domaine (entités, objets-valeurs, événements, fabriques, dépôts, services, façades), implémentation des commandes (`application.usecases.implementation`), définitions d'étapes et stubs des contrats Cucumber, workflow GitHub Actions ; publication du code dans le dépôt | 50 % |
| Mohamed Nefsi | Document : hypothèses et décisions de conception, diagrammes de classes du modèle du domaine, réalisations des cas d'utilisation (diagrammes de séquence de niveaux 1 et 2), corrections des contrats du livrable 1, références et relecture | 50 % |

Le travail a été réparti également entre les deux membres. Comme Yahya Bensalih est responsable de publier le code dans le dépôt, la plupart des commits sont à son nom ; l'historique des commits ne reflète donc pas à lui seul la contribution de Mohamed Nefsi, qui a porté sur la conception et le document.

---

## 4. Hypothèses et décisions de conception

### 4.1 Architecture et couches

1. **Couches.** Le domaine (`seg3x02.carhms.domain`) ne dépend d'aucun cadriciel (ni Spring, ni bibliothèque externe). La couche application (`seg3x02.carhms.application`) dépend du domaine et jamais l'inverse. Le câblage Spring (beans) sera fait au livrable 3 ; c'est pourquoi les façades et les implémentations de commandes ne portent pas encore d'annotations Spring.
2. **Organisation d'un sous-domaine.** Chaque sous-domaine a les paquetages `entities`, `valueobjects`, `events`, `factories`, `repositories`, `services` (au besoin) et `facade` (interface) avec `facade.implementation` (implémentation).
3. **Façades.** Les façades reçoivent des objets-valeurs ou des types simples, et non les DTO de la couche application, pour que le domaine ne dépende pas de la couche application. Les implémentations de commandes traduisent les DTO en objets-valeurs.
4. **Fabriques et dépôts.** Ce sont des interfaces du domaine ; leurs implémentations sont des stubs dans les sources de test (`src/test/kotlin/.../stubs`). Une fabrique attribue l'identifiant (UUID) et l'état initial ; un dépôt récupère et stocke un agrégat entier.
5. **Événements de domaine.** Chaque changement d'état d'une postcondition émet un événement (voir le tableau de la section 6.0). Ils sont émis par les façades, après la sauvegarde, au moyen du port `DomainEventEmitter` (stub `DomainEventEmitterStub` dans les tests).
6. **Signalement des refus.** Le domaine signale une règle violée par `BusinessRuleException` et un objet-valeur invalide par `IllegalArgumentException`. L'implémentation de chaque commande les intercepte (fonction `attempt`) et retourne `null` ou `false`, conformément aux signatures du livrable 1.
7. **Temps.** Les implémentations de commandes reçoivent une `java.time.Clock` et transmettent `now` au domaine. Le domaine ne lit jamais l'horloge système, ce qui rend les contrats reproductibles (horloge de test fixée au 2026-10-01 08 h 00).
8. **Transactions.** Les commandes qui touchent plusieurs agrégats (ex. : annuler une randonnée puis annuler ses inscriptions) seront rendues atomiques au livrable 3 (transaction Spring). Au livrable 2, l'ordre des appels garantit qu'une règle violée est détectée avant tout changement.

### 4.2 Noyau partagé

9. `TrailDifficulty`, `SkillLevel`, `Actor` et `BusinessRuleException` forment un **noyau partagé** (`domain.common`), parce qu'ils sont utilisés par les sous-domaines Sentiers, Randonnées, Randonneurs et Inscriptions.
10. Rangs : difficulté facile = 1, modéré = 2, difficile = 3, très difficile = 4 ; niveau débutant = 1, intermédiaire = 2, avancé = 3, expert = 4. Un randonneur peut faire une randonnée si `rang(difficulté) ≤ rang(niveau) + 1`. Un organisateur peut diriger une randonnée si `rang(difficulté) ≤ rang(niveau d'organisateur)`.
11. `Actor` représente l'auteur d'une transition ; un `userId` nul représente le **Système** (fermeture, passage à complète, réouverture).

### 4.3 Décisions par sous-domaine

12. **Randonnées.** `Hike` garde une copie figée du sentier (`TrailSnapshot` : id, nom, difficulté, point de départ, coordonnées). Les données du catalogue sont copiées à la création pour que la randonnée reste cohérente même si la CCN modifie le sentier. Le statut « terminée » n'est pas stocké : il est calculé (`isCompleted(now)`).
13. **Historique.** L'historique du cycle de vie est une liste d'objets-valeurs `StatusTransition` (de, vers, auteur, heure, motif) dans l'agrégat `Hike` ; la création est consignée comme une transition « ∅ → ouverte » faite par l'organisateur.
14. **Date limite.** La date limite d'inscription est au plus 14 jours avant le début et au plus tard au début (invariants de l'objet-valeur `HikeSchedule`). Une randonnée doit commencer après `now`.
15. **Inscriptions.** `Registration` est un agrégat distinct de `Hike` (une randonnée peut avoir de nombreuses inscriptions modifiées de façon concurrente). La capacité est vérifiée par la façade Inscriptions à partir du nombre d'inscriptions confirmées ; la façade retourne `hikeBecameFull` ou `spotFreed`, et la commande demande alors à la façade Randonnées de changer le statut. La position en liste d'attente n'est pas stockée : elle est calculée par `WaitlistService` (ordre de l'heure d'inscription).
16. **Couche anticorruption interne.** La façade Inscriptions ne connaît ni `Hiker` ni `Hike` : la commande lui passe les objets-valeurs de traduction `ParticipantProfile` et `HikeOffering`.
17. **Inscriptions et annulations après la date limite.** Elles sont refusées dès que la date limite est atteinte ou que la randonnée n'est plus ouverte ou complète (`Hike.acceptsRegistrationChanges`).
18. **Randonneurs.** `LeaderCertification` est une entité interne à l'agrégat `Hiker` (identité : numéro de certificat, unique dans le club). `InvitationCode` est un agrégat séparé (référence par id vers le randonneur qui l'a utilisé). Un mineur (moins de 18 ans à la date de l'acceptation) doit avoir un tuteur légal : invariant vérifié à la construction de `Hiker`.
19. **Validation des coordonnées.** Un téléphone a de 8 à 20 caractères : chiffres, espaces, tirets, points, parenthèses, avec un « + » initial facultatif (« abc » est refusé). Un mot de passe a au moins 8 caractères.
20. **Identité.** Les rôles sont `HIKER`, `ORGANIZER` et `ADMINISTRATOR`. Le compte d'un randonneur a le même identifiant que le randonneur. Un administrateur a un compte sans profil de randonneur. L'enregistrement d'une certification accorde aussi le rôle `ORGANIZER`. Les autorisations (administrateur, organisateur de la randonnée, propriétaire de l'inscription ou du profil) sont vérifiées dans les commandes à partir de l'identifiant du demandeur reçu dans le DTO.
21. **Notifications.** La façade Notifications rédige (service `MessageComposer`) et consigne chaque courriel (agrégat `Notification`). L'envoi technique se fait par le service externe `EmailService` (paquetage `application.services`), appelé par la commande, qui marque ensuite la notification comme envoyée.
22. **Météo.** Le sous-domaine générique Météo ne contient que l'objet-valeur `Forecast` ; l'accès au service météorologique est le service externe `WeatherService` (`application.services`). Si le service est indisponible (exception), le rappel part sans avertissement.
23. **Rappel.** Un rappel n'est envoyé qu'une fois et seulement aux inscriptions confirmées. `Hike.markReminderSent` est appelé **avant** l'envoi pour garantir l'unicité ; il refuse une randonnée annulée, commencée ou déjà rappelée.
24. **Sentiers.** Saisons d'ouverture : « été » = mai à octobre, « hiver » = décembre à mars, « toute l'année ». Le sous-domaine Sentiers est en lecture seule pour les cas d'utilisation de ce livrable ; la synchronisation avec la CCN (couche anticorruption) sera implémentée au livrable 3.
25. **Rapports.** Le cas « Générer le rapport d'utilisation des sentiers » n'est pas réalisé (exclu par l'énoncé) ; seuls ses objets-valeurs (`TrailUsageReport`, `ReportingPeriod`) sont modélisés.

### 4.4 Changements aux artefacts du livrable 1

26. `HikerProfileUpdateDto` reçoit un champ `requesterId`. Sans lui, la commande ne pouvait pas vérifier le scénario « Un randonneur ne modifie pas le profil d'un autre ».
27. Dans `sign_up_for_hike.feature`, la précondition « Soit l'adhésion de « Léa » est « <statut> » » devient « Soit l'adhésion de « Léa » a été mise à « <statut> » ». Le texte original était identique à une vérification (« Alors ») du contrat `update_hiker_administrative_info.feature`, ce qu'une seule définition d'étape Cucumber ne peut pas servir aux deux.
28. Dans les DTO, les énumérations (niveau, statut d'adhésion, difficulté, niveau d'organisateur) sont transmises par leur nom (`INTERMEDIATE`, `EXPIRED`, `DIFFICULT`…). Une valeur inconnue (ex. « gelée ») est refusée.
29. Les contrats utilisent `cucumber-picocontainer` (au lieu de `cucumber-spring`) pour partager l'état d'un scénario (`CarHmsWorld`) entre les classes d'étapes, sans démarrer de contexte Spring. Le wrapper Gradle (`gradlew`) a été ajouté pour exécuter `./gradlew test`.

---

## 5. Modèle du domaine

**Légende.** `<<AggregateRoot>>` : entité racine d'un agrégat ; `<<Entity>>` : entité ; `<<ValueObject>>` : objet-valeur ; `<<enumeration>>` : objet-valeur énuméré. Un `namespace` délimite un agrégat. Les associations internes à un agrégat sont des agrégations UML (losange vide). Une association vers un concept d'un autre agrégat est une **référence par id** : attribut `xxxId: UUID` (ou ensemble d'ids), avec la multiplicité indiquée dans la note.

### 5.0 Noyau partagé (`domain.common`)

```mermaid
classDiagram
    direction LR
    class TrailDifficulty {
        <<enumeration>>
        EASY
        MODERATE
        DIFFICULT
        VERY_DIFFICULT
        +rank: Int
        +isAtMost(other) Boolean
    }
    class SkillLevel {
        <<enumeration>>
        BEGINNER
        INTERMEDIATE
        ADVANCED
        EXPERT
        +rank: Int
        +canAttempt(difficulty) Boolean
    }
    class Actor {
        <<ValueObject>>
        +userId: UUID [0..1]
        +isSystem: Boolean
    }
    class DomainEvent {
        <<interface>>
        +eventId: UUID
        +occurredOn: LocalDateTime
    }
    class DomainEventEmitter {
        <<interface>>
        +emit(event: DomainEvent)
    }
    DomainEventEmitter ..> DomainEvent : émet
```

### 5.1 Gestion des randonnées (cœur)

```mermaid
classDiagram
    direction LR
    namespace AgregatRandonnee {
        class Hike {
            <<AggregateRoot>>
            +id: UUID
            +organizerId: UUID
            +title: String
            +description: String
            +status: HikeStatus
            +reminderSentAt: LocalDateTime [0..1]
            +isListed() Boolean
            +acceptsRegistrationChanges(now) Boolean
            +hasStarted(now) Boolean
            +isCompleted(now) Boolean
            +markFull(now)
            +reopen(now)
            +close(now)
            +cancel(by, reason, now)
            +markReminderSent(now)
        }
        class HikeSchedule {
            <<ValueObject>>
            +start: LocalDateTime
            +expectedDurationMinutes: Int
            +registrationDeadline: LocalDateTime
        }
        class Capacity {
            <<ValueObject>>
            +value: Int
        }
        class TrailSnapshot {
            <<ValueObject>>
            +trailId: UUID
            +name: String
            +difficulty: TrailDifficulty
            +startingPoint: String
            +latitude: Double
            +longitude: Double
        }
        class StatusTransition {
            <<ValueObject>>
            +from: HikeStatus [0..1]
            +to: HikeStatus
            +actor: Actor
            +at: LocalDateTime
            +reason: String [0..1]
        }
        class HikeStatus {
            <<enumeration>>
            OPEN
            FULL
            CLOSED
            CANCELLED
        }
    }
    class HikeSearchCriteria {
        <<ValueObject>>
        +trailName: String [0..1]
        +date: LocalDate [0..1]
        +difficulty: TrailDifficulty [0..1]
        +maxDifficulty: TrailDifficulty [0..1]
    }
    Hike "1" o-- "1" HikeSchedule : schedule
    Hike "1" o-- "1" Capacity : capacity
    Hike "1" o-- "1" TrailSnapshot : trail
    Hike "1" o-- "1..*" StatusTransition : history
    Hike "*" --> "1" HikeStatus : status
    note for Hike "organizerId : référence par id vers Hiker (1)<br>TrailSnapshot.trailId : référence par id vers Trail (1)<br>Un Trail peut avoir 0..* randonnées"
```

| Fabrique | Dépôt | Services de domaine | Événements | Façade |
| --- | --- | --- | --- | --- |
| `HikeFactory` | `HikeRepository` | `HikeSearchService` | `HikeCreated`, `HikeBecameFull`, `HikeReopened`, `HikeClosed`, `HikeCancelled`, `HikeReminderSent` | `HikeFacade` |

### 5.2 Inscriptions et liste d'attente (cœur)

```mermaid
classDiagram
    direction LR
    namespace AgregatInscription {
        class Registration {
            <<AggregateRoot>>
            +id: UUID
            +hikerId: UUID
            +hikeId: UUID
            +registeredAt: LocalDateTime
            +status: RegistrationStatus
            +cancelledAt: LocalDateTime [0..1]
            +isActive: Boolean
            +belongsTo(hikerId) Boolean
            +promote()
            +cancel(now)
        }
        class RegistrationStatus {
            <<enumeration>>
            CONFIRMED
            WAITLISTED
            CANCELLED
        }
    }
    class ParticipantProfile {
        <<ValueObject>>
        +hikerId: UUID
        +activeMember: Boolean
        +skillLevel: SkillLevel
    }
    class HikeOffering {
        <<ValueObject>>
        +hikeId: UUID
        +difficulty: TrailDifficulty
        +capacity: Int
        +acceptsRegistrationChanges: Boolean
    }
    class SignUpOutcome {
        <<ValueObject>>
        +waitlistPosition: Int [0..1]
        +hikeBecameFull: Boolean
    }
    class CancellationOutcome {
        <<ValueObject>>
        +spotFreed: Boolean
    }
    class EligibilityPolicy {
        <<DomainService>>
        +check(participant, offering, existing)
    }
    class WaitlistService {
        <<DomainService>>
        +waitlist(registrations) List
        +positionOf(registration, registrations) Int
        +next(registrations) Registration
        +confirmedCount(registrations) Int
    }
    Registration "*" --> "1" RegistrationStatus : status
    SignUpOutcome "0..*" --> "1" Registration : registration
    CancellationOutcome "0..*" --> "1" Registration : cancelled
    CancellationOutcome "0..*" --> "0..1" Registration : promoted
    EligibilityPolicy ..> ParticipantProfile
    EligibilityPolicy ..> HikeOffering
    note for Registration "hikerId : référence par id vers Hiker (1) ; un randonneur a 0..* inscriptions<br>hikeId : référence par id vers Hike (1) ; une randonnée a 0..* inscriptions"
```

| Fabrique | Dépôt | Services de domaine | Événements | Façade |
| --- | --- | --- | --- | --- |
| `RegistrationFactory` | `RegistrationRepository` | `EligibilityPolicy`, `WaitlistService` | `HikerSignedUp`, `HikerWaitlisted`, `RegistrationCancelled`, `WaitlistedHikerPromoted` | `RegistrationFacade` |

### 5.3 Randonneurs et organisateurs (support)

```mermaid
classDiagram
    direction LR
    namespace AgregatRandonneur {
        class Hiker {
            <<AggregateRoot>>
            +id: UUID
            +dateOfBirth: LocalDate
            +skillLevel: SkillLevel
            +membershipStatus: MembershipStatus
            +isActiveMember: Boolean
            +isMinorOn(date) Boolean
            +updateProfile(name, phone, address, contact)
            +changeMembershipStatus(status)
            +changeSkillLevel(level)
            +recordCertification(certification)
            +canOrganize(difficulty, on) Boolean
        }
        class LeaderCertification {
            <<Entity>>
            +certificateNumber: String
            +issueDate: LocalDate
            +expiryDate: LocalDate
            +organizerLevel: TrailDifficulty
            +isValidOn(date) Boolean
        }
        class Email {
            <<ValueObject>>
            +value: String
        }
        class PersonName {
            <<ValueObject>>
            +firstName: String
            +lastName: String
        }
        class PhoneNumber {
            <<ValueObject>>
            +value: String
        }
        class Address {
            <<ValueObject>>
            +street: String
            +city: String
            +province: String
            +postalCode: String
        }
        class EmergencyContact {
            <<ValueObject>>
            +name: String
        }
        class Waiver {
            <<ValueObject>>
            +acceptedAt: LocalDateTime
            +guardianName: String [0..1]
        }
        class MembershipStatus {
            <<enumeration>>
            ACTIVE
            EXPIRED
            SUSPENDED
        }
    }
    namespace AgregatCodeInvitation {
        class InvitationCode {
            <<AggregateRoot>>
            +code: String
            +usedBy: UUID [0..1]
            +usedAt: LocalDateTime [0..1]
            +isUsed: Boolean
            +markUsed(hikerId, at)
        }
    }
    Hiker "1" o-- "1" Email : email
    Hiker "1" o-- "1" PersonName : name
    Hiker "1" o-- "1" PhoneNumber : phone
    Hiker "1" o-- "1" Address : address
    Hiker "1" o-- "1" EmergencyContact : emergencyContact
    EmergencyContact "1" o-- "1" PhoneNumber : phone
    Hiker "1" o-- "1" Waiver : waiver
    Hiker "1" o-- "0..1" LeaderCertification : certification
    Hiker "*" --> "1" MembershipStatus : membershipStatus
    note for InvitationCode "usedBy : référence par id vers Hiker (0..1)<br>un randonneur a utilisé exactement 1 code"
```

| Fabrique | Dépôts | Événements | Façade |
| --- | --- | --- | --- |
| `HikerFactory` (randonneur, certification) | `HikerRepository`, `InvitationCodeRepository` | `HikerRegistered`, `InvitationCodeUsed`, `HikerProfileUpdated`, `MembershipStatusChanged`, `SkillLevelChanged`, `LeaderCertificationRecorded` | `HikerFacade` |

### 5.4 Catalogue des sentiers (support)

```mermaid
classDiagram
    direction LR
    namespace AgregatSentier {
        class Trail {
            <<AggregateRoot>>
            +id: UUID
            +nccId: String
            +name: String
            +difficulty: TrailDifficulty
            +sector: String
            +hikingAllowed: Boolean
            +isOpenForHikingOn(date) Boolean
        }
        class Season {
            <<ValueObject>>
            +firstMonth: Month
            +lastMonth: Month
            +contains(date) Boolean
        }
        class StartingPoint {
            <<ValueObject>>
            +name: String
            +latitude: Double
            +longitude: Double
        }
    }
    Trail "1" o-- "1" Season : season
    Trail "1" o-- "1" StartingPoint : startingPoint
    note for Trail "nccId : identifiant du sentier dans le jeu de données de la CCN"
```

| Fabrique | Dépôt | Événements | Façade |
| --- | --- | --- | --- |
| `TrailFactory` | `TrailRepository` | aucun (aucun changement d'état dans les cas d'utilisation de ce livrable) | `TrailFacade` |

### 5.5 Notifications et rappels (support)

```mermaid
classDiagram
    direction LR
    namespace AgregatNotification {
        class Notification {
            <<AggregateRoot>>
            +id: UUID
            +type: NotificationType
            +createdAt: LocalDateTime
            +sentAt: LocalDateTime [0..1]
            +markSent(now)
        }
        class Recipient {
            <<ValueObject>>
            +hikerId: UUID
            +email: String
            +name: String
        }
        class MessageContent {
            <<ValueObject>>
            +subject: String
            +body: String
            +weatherWarning: Boolean
        }
        class NotificationType {
            <<enumeration>>
            SIGN_UP_CONFIRMED
            WAITLISTED
            PROMOTED
            HIKE_CANCELLED
            REMINDER
        }
    }
    class HikeReminderDetails {
        <<ValueObject>>
        +title: String
        +start: LocalDateTime
        +trailName: String
        +startingPoint: String
    }
    class MessageComposer {
        <<DomainService>>
        +signUpConfirmation(to, title) MessageContent
        +waitlistNotice(to, title, position) MessageContent
        +promotionNotice(to, title) MessageContent
        +cancellationNotice(to, title, reason) MessageContent
        +reminder(to, details, forecast) MessageContent
    }
    Notification "1" o-- "1" Recipient : recipient
    Notification "1" o-- "1" MessageContent : content
    Notification "*" --> "1" NotificationType : type
    MessageComposer ..> HikeReminderDetails
    MessageComposer ..> MessageContent : crée
    note for Recipient "hikerId : référence par id vers Hiker (1) ; un randonneur reçoit 0..* notifications"
```

| Fabrique | Dépôt | Service de domaine | Événements | Façade | Service externe |
| --- | --- | --- | --- | --- | --- |
| `NotificationFactory` | `NotificationRepository` | `MessageComposer` | `NotificationPrepared`, `NotificationSent` | `NotificationFacade` | `EmailService` (`application.services`) |

### 5.6 Météo (générique)

```mermaid
classDiagram
    direction LR
    class Forecast {
        <<ValueObject>>
        +date: LocalDate
        +summary: String
        +hasRainOrSnow: Boolean
    }
    class Precipitation {
        <<enumeration>>
        NONE
        RAIN
        SNOW
    }
    Forecast "*" --> "1" Precipitation : precipitation
    note for Forecast "Fournie par le service externe WeatherService (application.services)"
```

### 5.7 Identité et accès (générique)

```mermaid
classDiagram
    direction LR
    namespace AgregatCompte {
        class UserAccount {
            <<AggregateRoot>>
            +id: UUID
            +email: String
            +hasRole(role) Boolean
            +grant(role) Boolean
            +changePassword(hash)
        }
        class PasswordHash {
            <<ValueObject>>
            +value: String
        }
        class Role {
            <<enumeration>>
            HIKER
            ORGANIZER
            ADMINISTRATOR
        }
    }
    UserAccount "1" o-- "1" PasswordHash : passwordHash
    UserAccount "*" --> "1..*" Role : roles
    note for UserAccount "id : même valeur que Hiker.id pour un randonneur (référence par id, 0..1 Hiker)"
```

| Fabrique | Dépôt | Événements | Façade | Service externe |
| --- | --- | --- | --- | --- |
| `UserAccountFactory` | `UserAccountRepository` | `UserAccountCreated`, `RoleGranted`, `PasswordChanged` | `IdentityFacade` | `PasswordHasher` (`application.services`) |

### 5.8 Rapports d'utilisation des sentiers (support)

```mermaid
classDiagram
    direction LR
    class TrailUsageReport {
        <<ValueObject>>
        +trailId: UUID
        +trailName: String
        +hikeCount: Int
        +confirmedParticipants: Int
        +cancelledHikes: Int
    }
    class ReportingPeriod {
        <<ValueObject>>
        +from: LocalDate
        +to: LocalDate
        +contains(date) Boolean
    }
    TrailUsageReport "1" o-- "1" ReportingPeriod : period
    note for TrailUsageReport "trailId : référence par id vers Trail (1) ; rapport calculé, en lecture seule"
```

---

## 6. Réalisations de cas d'utilisation

### 6.0 Conventions

* **Niveau 1** : collaboration entre l'implémentation de la commande (couche application, paquetage `application.usecases.implementation`) et les **façades** des sous-domaines et les services externes (`application.services`).
* **Niveau 2** : ce qui se passe **dans les façades** : fabriques (création), dépôts (récupération et stockage), agrégats et services de domaine, et émission d'un événement de domaine par changement d'état.
* Un refus (règle violée) est une exception du domaine que la commande traduit en `null` ou `false` ; il est montré par un fragment `alt` lorsqu'il éclaire la réalisation.
* La sous-réalisation **N – Envoyer une notification** (section 6.12) est commune à plusieurs cas d'utilisation : `prepareXxx` puis `EmailService.send` puis `markSent`.

| Cas d'utilisation | Commande(s) | Événements émis (postconditions) |
| --- | --- | --- |
| Consulter les randonnées | `listOpenHikes`, `searchHikes`, `listHikesForHiker` | aucun (lecture seule) |
| S'enregistrer | `registerHiker` | `HikerRegistered`, `InvitationCodeUsed`, `UserAccountCreated` |
| S'inscrire à une randonnée | `signUpForHike` | `HikerSignedUp` ou `HikerWaitlisted`, `HikeBecameFull` (si dernière place), `NotificationPrepared`, `NotificationSent` |
| Annuler une inscription | `cancelSignUp` | `RegistrationCancelled`, `WaitlistedHikerPromoted` + notification, ou `HikeReopened` |
| Mettre à jour son profil | `updateHikerProfile` | `HikerProfileUpdated`, `PasswordChanged` (si nouveau mot de passe) |
| Mettre à jour les informations administratives | `updateHikerAdministrativeInfo` | `MembershipStatusChanged`, `SkillLevelChanged` |
| Enregistrer une certification | `recordLeaderCertification` | `LeaderCertificationRecorded`, `RoleGranted` |
| Créer une randonnée | `createHike` | `HikeCreated` |
| Annuler une randonnée | `cancelHike` | `HikeCancelled`, `RegistrationCancelled` (×n), notifications (×n) |
| Fermer une randonnée | `closeHike` | `HikeClosed` |
| Envoyer les rappels | `sendHikeReminders` | `HikeReminderSent`, notifications (×n) |

### 6.1 Consulter les randonnées

**Niveau 1**

```mermaid
sequenceDiagram
    actor V as Visiteur / Randonneur
    participant UC as BrowseHikesImpl
    participant KF as HikeFacade
    participant HF as HikerFacade
    participant RF as RegistrationFacade
    alt listOpenHikes()
        V->>UC: listOpenHikes()
        UC->>KF: searchHikes(HikeSearchCriteria())
    else searchHikes(dto)
        V->>UC: searchHikes(HikeSearchDto)
        UC->>KF: searchHikes(HikeSearchCriteria(trailName, date, difficulty))
    else listHikesForHiker(hikerId)
        V->>UC: listHikesForHiker(hikerId)
        UC->>HF: getHiker(hikerId)
        HF-->>UC: hiker
        Note over UC: maxDifficulty = difficulté la plus élevée telle que skillLevel.canAttempt(d)
        UC->>KF: searchHikes(HikeSearchCriteria(maxDifficulty))
    end
    KF-->>UC: hikes (ouvertes ou complètes, triées par date)
    loop pour chaque randonnée
        UC->>HF: getHiker(organizerId)
        HF-->>UC: organisateur
        UC->>RF: countConfirmed(hikeId)
        RF-->>UC: confirmés
        Note over UC: HikeSummaryDto (places restantes = capacité − confirmés)
    end
    UC-->>V: List<HikeSummaryDto>
```

**Niveau 2**

```mermaid
sequenceDiagram
    participant KF as HikeFacadeImpl
    participant Repo as HikeRepository
    participant SS as HikeSearchService
    participant RF as RegistrationFacadeImpl
    participant RR as RegistrationRepository
    participant WS as WaitlistService
    KF->>Repo: findAll()
    Repo-->>KF: hikes
    KF->>SS: select(hikes, criteria)
    Note over SS: garde isListed(), filtre sentier, date, difficulté, difficulté max, trie par début
    SS-->>KF: hikes
    RF->>RR: findByHike(hikeId)
    RR-->>RF: registrations
    RF->>WS: confirmedCount(registrations)
    WS-->>RF: n
```

### 6.2 S'enregistrer

**Niveau 1**

```mermaid
sequenceDiagram
    actor V as Visiteur (membre invité)
    participant UC as RegisterHikerImpl
    participant HF as HikerFacade
    participant PH as PasswordHasher
    participant IF as IdentityFacade
    V->>UC: registerHiker(HikerRegistrationDto)
    Note over UC: DTO → Email, PersonName, PhoneNumber, Address, EmergencyContact, SkillLevel
    UC->>HF: registerHiker(code, email, name, …, waiverAccepted, guardianName, now)
    alt code inconnu ou utilisé, courriel déjà utilisé, décharge refusée, mineur sans tuteur
        HF-->>UC: BusinessRuleException
        UC-->>V: null
    else enregistrement valide
        HF-->>UC: hikerId
        UC->>PH: hash(password)
        PH-->>UC: hash
        UC->>IF: createAccount(hikerId, email, PasswordHash, {HIKER}, now)
        UC-->>V: hikerId
    end
```

**Niveau 2**

```mermaid
sequenceDiagram
    participant HF as HikerFacadeImpl
    participant CR as InvitationCodeRepository
    participant HR as HikerRepository
    participant Fac as HikerFactory
    participant H as h : Hiker
    participant C as code : InvitationCode
    participant IF as IdentityFacadeImpl
    participant AF as UserAccountFactory
    participant AR as UserAccountRepository
    participant EE as DomainEventEmitter
    HF->>CR: find(code)
    CR-->>HF: code (vérifie !isUsed)
    HF->>HR: findByEmail(email)
    HR-->>HF: null (courriel unique)
    HF->>Fac: createHiker(email, name, …, Waiver(now, guardianName))
    Fac->>H: «create» (adhésion ACTIVE, invariant mineur ⇒ tuteur)
    Fac-->>HF: h
    HF->>HR: save(h)
    HF->>C: markUsed(h.id, now)
    HF->>CR: save(code)
    HF->>EE: emit(HikerRegistered)
    HF->>EE: emit(InvitationCodeUsed)
    IF->>AR: findByEmail(email)
    IF->>AF: createAccount(hikerId, email, hash, {HIKER})
    AF-->>IF: account
    IF->>AR: save(account)
    IF->>EE: emit(UserAccountCreated)
```

### 6.3 S'inscrire à une randonnée

**Niveau 1**

```mermaid
sequenceDiagram
    actor R as Randonneur
    participant UC as SignUpForHikeImpl
    participant HF as HikerFacade
    participant KF as HikeFacade
    participant RF as RegistrationFacade
    participant NF as NotificationFacade
    participant ES as EmailService
    R->>UC: signUpForHike(SignUpDto)
    UC->>HF: getHiker(hikerId)
    HF-->>UC: hiker
    UC->>KF: getHike(hikeId)
    KF-->>UC: hike
    Note over UC: ParticipantProfile(hiker) et HikeOffering(hike, now)
    UC->>RF: signUp(participant, offering, now)
    alt non admissible (adhésion, niveau, statut, date limite, double inscription)
        RF-->>UC: BusinessRuleException
        UC-->>R: null
    else admissible
        RF-->>UC: SignUpOutcome
        opt outcome.hikeBecameFull
            UC->>KF: markFull(hikeId, now)
        end
        alt place confirmée
            UC->>NF: prepareSignUpConfirmation(recipient, title, now)
        else liste d'attente
            UC->>NF: prepareWaitlistNotice(recipient, title, position, now)
        end
        NF-->>UC: notification
        Note over UC,ES: N – Envoyer une notification (6.12)
        UC-->>R: registrationId
    end
```

**Niveau 2**

```mermaid
sequenceDiagram
    participant RF as RegistrationFacadeImpl
    participant RR as RegistrationRepository
    participant EP as EligibilityPolicy
    participant WS as WaitlistService
    participant Fac as RegistrationFactory
    participant KF as HikeFacadeImpl
    participant KR as HikeRepository
    participant K as hike : Hike
    participant EE as DomainEventEmitter
    RF->>RR: findByHike(hikeId)
    RR-->>RF: existing
    RF->>EP: check(participant, offering, existing)
    RF->>WS: confirmedCount(existing)
    WS-->>RF: confirmed
    alt confirmed < capacity
        RF->>Fac: createRegistration(hikerId, hikeId, CONFIRMED, now)
        Fac-->>RF: registration
        RF->>RR: save(registration)
        RF->>EE: emit(HikerSignedUp)
    else randonnée complète
        RF->>Fac: createRegistration(hikerId, hikeId, WAITLISTED, now)
        Fac-->>RF: registration
        RF->>RR: save(registration)
        RF->>WS: positionOf(registration, existing + registration)
        WS-->>RF: position
        RF->>EE: emit(HikerWaitlisted)
    end
    opt dernière place prise
        KF->>KR: find(hikeId)
        KR-->>KF: hike
        KF->>K: markFull(now)
        Note over K: OPEN → FULL, transition consignée par le Système
        KF->>KR: save(hike)
        KF->>EE: emit(HikeBecameFull)
    end
```

### 6.4 Annuler une inscription

**Niveau 1**

```mermaid
sequenceDiagram
    actor R as Randonneur
    participant UC as CancelSignUpImpl
    participant RF as RegistrationFacade
    participant KF as HikeFacade
    participant HF as HikerFacade
    participant NF as NotificationFacade
    participant ES as EmailService
    R->>UC: cancelSignUp(CancelSignUpDto)
    UC->>RF: getRegistration(registrationId)
    RF-->>UC: registration
    UC->>KF: getHike(registration.hikeId)
    KF-->>UC: hike
    UC->>RF: cancelRegistration(registrationId, hikerId, HikeOffering(hike, now), now)
    alt inscription d'un autre ou date limite passée
        RF-->>UC: BusinessRuleException
        UC-->>R: false
    else annulation permise
        RF-->>UC: CancellationOutcome
        opt outcome.promoted ≠ null
            UC->>HF: getHiker(promoted.hikerId)
            HF-->>UC: hiker promu
            UC->>NF: preparePromotionNotice(recipient, title, now)
            NF-->>UC: notification
            Note over UC,ES: N – Envoyer une notification (6.12)
        end
        opt outcome.spotFreed et hike.status = FULL
            UC->>KF: reopen(hikeId, now)
        end
        UC-->>R: true
    end
```

**Niveau 2**

```mermaid
sequenceDiagram
    participant RF as RegistrationFacadeImpl
    participant RR as RegistrationRepository
    participant G as registration : Registration
    participant WS as WaitlistService
    participant P as promoted : Registration
    participant KF as HikeFacadeImpl
    participant KR as HikeRepository
    participant K as hike : Hike
    participant EE as DomainEventEmitter
    RF->>RR: find(registrationId)
    RR-->>RF: registration
    Note over RF: belongsTo(requester) ? offering.acceptsRegistrationChanges ?
    RF->>G: cancel(now)
    RF->>RR: save(registration)
    RF->>EE: emit(RegistrationCancelled)
    opt l'inscription annulée était confirmée
        RF->>RR: findByHike(hikeId)
        RR-->>RF: registrations
        RF->>WS: next(registrations)
        WS-->>RF: premier en attente ou null
        opt premier en attente
            RF->>P: promote()
            RF->>RR: save(promoted)
            RF->>EE: emit(WaitlistedHikerPromoted)
        end
    end
    opt place libérée sans liste d'attente
        KF->>KR: find(hikeId)
        KF->>K: reopen(now)
        Note over K: FULL → OPEN, consignée par le Système
        KF->>KR: save(hike)
        KF->>EE: emit(HikeReopened)
    end
```

### 6.5 Mettre à jour son profil

**Niveau 1**

```mermaid
sequenceDiagram
    actor R as Randonneur
    participant UC as UpdateHikerImpl
    participant HF as HikerFacade
    participant PH as PasswordHasher
    participant IF as IdentityFacade
    R->>UC: updateHikerProfile(HikerProfileUpdateDto)
    alt requesterId ≠ hikerId, ou donnée invalide (ex. téléphone « abc »)
        UC-->>R: false
    else
        UC->>HF: updateProfile(hikerId, PersonName, PhoneNumber, Address, EmergencyContact, now)
        opt newPassword fourni
            UC->>PH: hash(newPassword)
            PH-->>UC: hash
            UC->>IF: changePassword(hikerId, PasswordHash, now)
        end
        UC-->>R: true
    end
```

**Niveau 2**

```mermaid
sequenceDiagram
    participant HF as HikerFacadeImpl
    participant HR as HikerRepository
    participant H as hiker : Hiker
    participant IF as IdentityFacadeImpl
    participant AR as UserAccountRepository
    participant A as account : UserAccount
    participant EE as DomainEventEmitter
    HF->>HR: find(hikerId)
    HR-->>HF: hiker
    HF->>H: updateProfile(name, phone, address, contact)
    HF->>HR: save(hiker)
    HF->>EE: emit(HikerProfileUpdated)
    opt nouveau mot de passe
        IF->>AR: find(hikerId)
        AR-->>IF: account
        IF->>A: changePassword(hash)
        IF->>AR: save(account)
        IF->>EE: emit(PasswordChanged)
    end
```

### 6.6 Mettre à jour les informations administratives d'un randonneur

**Niveau 1**

```mermaid
sequenceDiagram
    actor A as Administrateur
    participant UC as UpdateHikerImpl
    participant IF as IdentityFacade
    participant HF as HikerFacade
    A->>UC: updateHikerAdministrativeInfo(HikerAdminUpdateDto)
    UC->>IF: hasRole(adminId, ADMINISTRATOR)
    IF-->>UC: estAdmin
    alt pas administrateur, ou statut/niveau inconnu
        UC-->>A: false
    else
        UC->>HF: getHiker(hikerId)
        HF-->>UC: hiker
        opt membershipStatus fourni
            UC->>HF: changeMembershipStatus(hikerId, status, now)
        end
        opt skillLevel fourni
            UC->>HF: changeSkillLevel(hikerId, level, now)
        end
        UC-->>A: true
    end
```

**Niveau 2**

```mermaid
sequenceDiagram
    participant IF as IdentityFacadeImpl
    participant AR as UserAccountRepository
    participant HF as HikerFacadeImpl
    participant HR as HikerRepository
    participant H as hiker : Hiker
    participant EE as DomainEventEmitter
    IF->>AR: find(adminId)
    AR-->>IF: account (hasRole ADMINISTRATOR)
    HF->>HR: find(hikerId)
    HR-->>HF: hiker
    HF->>H: changeMembershipStatus(status)
    HF->>HR: save(hiker)
    HF->>EE: emit(MembershipStatusChanged)
    HF->>H: changeSkillLevel(level)
    HF->>HR: save(hiker)
    HF->>EE: emit(SkillLevelChanged)
```

### 6.7 Enregistrer une certification de chef de randonnée

**Niveau 1**

```mermaid
sequenceDiagram
    actor A as Administrateur
    participant UC as UpdateHikerImpl
    participant IF as IdentityFacade
    participant HF as HikerFacade
    A->>UC: recordLeaderCertification(LeaderCertificationCreateDto)
    UC->>IF: hasRole(adminId, ADMINISTRATOR)
    IF-->>UC: estAdmin
    alt pas administrateur
        UC-->>A: false
    else
        UC->>HF: recordLeaderCertification(hikerId, number, issue, expiry, level, now)
        alt numéro déjà utilisé ou expiration ≤ délivrance
            HF-->>UC: BusinessRuleException
            UC-->>A: false
        else
            UC->>IF: grantRole(hikerId, ORGANIZER, now)
            UC-->>A: true
        end
    end
```

**Niveau 2**

```mermaid
sequenceDiagram
    participant HF as HikerFacadeImpl
    participant HR as HikerRepository
    participant Fac as HikerFactory
    participant H as hiker : Hiker
    participant IF as IdentityFacadeImpl
    participant AR as UserAccountRepository
    participant A as account : UserAccount
    participant EE as DomainEventEmitter
    HF->>HR: find(hikerId)
    HR-->>HF: hiker
    HF->>HR: findByCertificateNumber(number)
    HR-->>HF: null (numéro libre)
    HF->>Fac: createLeaderCertification(number, issue, expiry, level)
    Fac-->>HF: certification (invariant expiry > issue)
    HF->>H: recordCertification(certification)
    HF->>HR: save(hiker)
    HF->>EE: emit(LeaderCertificationRecorded)
    IF->>AR: find(hikerId)
    AR-->>IF: account
    IF->>A: grant(ORGANIZER)
    IF->>AR: save(account)
    IF->>EE: emit(RoleGranted)
```

### 6.8 Créer une randonnée

**Niveau 1**

```mermaid
sequenceDiagram
    actor O as Organisateur
    participant UC as CreateHikeImpl
    participant TF as TrailFacade
    participant HF as HikerFacade
    participant KF as HikeFacade
    O->>UC: createHike(HikeCreateDto)
    UC->>TF: getTrail(trailId)
    TF-->>UC: trail
    UC->>TF: isOpenForHiking(trailId, date)
    TF-->>UC: permis et en saison ?
    UC->>HF: canOrganize(organizerId, trail.difficulty, date)
    HF-->>UC: certification valide et niveau suffisant ?
    alt sentier non permis / hors saison, ou organisateur non qualifié
        UC-->>O: null
    else
        Note over UC: TrailSnapshot(trail)
        UC->>KF: createHike(organizerId, snapshot, title, description, start, duration, deadline, capacity, now)
        alt titre vide, capacité ≤ 0, durée ≤ 0, date limite invalide
            KF-->>UC: exception
            UC-->>O: null
        else
            KF-->>UC: hikeId
            UC-->>O: hikeId
        end
    end
```

**Niveau 2**

```mermaid
sequenceDiagram
    participant TF as TrailFacadeImpl
    participant TR as TrailRepository
    participant T as trail : Trail
    participant HF as HikerFacadeImpl
    participant HR as HikerRepository
    participant H as organizer : Hiker
    participant KF as HikeFacadeImpl
    participant Fac as HikeFactory
    participant K as hike : Hike
    participant KR as HikeRepository
    participant EE as DomainEventEmitter
    TF->>TR: find(trailId)
    TR-->>TF: trail
    TF->>T: isOpenForHikingOn(date)
    HF->>HR: find(organizerId)
    HR-->>HF: organizer
    HF->>H: canOrganize(difficulty, date)
    Note over KF: HikeSchedule(start, duration, deadline), Capacity(capacity)
    KF->>Fac: createHike(organizerId, snapshot, title, description, schedule, capacity, now)
    Fac->>K: «create» statut OPEN
    Fac->>K: recordCreation(Actor(organizerId), now)
    Fac-->>KF: hike
    KF->>KR: save(hike)
    KF->>EE: emit(HikeCreated)
```

### 6.9 Annuler une randonnée

**Niveau 1**

```mermaid
sequenceDiagram
    actor O as Organisateur / Administrateur
    participant UC as CancelHikeImpl
    participant KF as HikeFacade
    participant IF as IdentityFacade
    participant RF as RegistrationFacade
    participant HF as HikerFacade
    participant NF as NotificationFacade
    participant ES as EmailService
    O->>UC: cancelHike(HikeCancelDto)
    UC->>KF: getHike(hikeId)
    KF-->>UC: hike
    UC->>IF: hasRole(requesterId, ADMINISTRATOR)
    IF-->>UC: estAdmin
    alt ni organisateur de la randonnée ni administrateur
        UC-->>O: false
    else
        UC->>KF: cancelHike(hikeId, Actor(requesterId), reason, now)
        alt motif vide, randonnée commencée ou déjà annulée
            KF-->>UC: BusinessRuleException
            UC-->>O: false
        else
            UC->>RF: cancelAllForHike(hikeId, now)
            RF-->>UC: inscriptions annulées
            loop pour chaque inscription annulée
                UC->>HF: getHiker(hikerId)
                HF-->>UC: hiker
                UC->>NF: prepareHikeCancellationNotice(recipient, title, reason, now)
                NF-->>UC: notification
                Note over UC,ES: N – Envoyer une notification (6.12)
            end
            UC-->>O: true
        end
    end
```

**Niveau 2**

```mermaid
sequenceDiagram
    participant KF as HikeFacadeImpl
    participant KR as HikeRepository
    participant K as hike : Hike
    participant RF as RegistrationFacadeImpl
    participant RR as RegistrationRepository
    participant G as r : Registration
    participant EE as DomainEventEmitter
    KF->>KR: find(hikeId)
    KR-->>KF: hike
    KF->>K: cancel(actor, reason, now)
    Note over K: → CANCELLED, transition consignée avec auteur et motif
    KF->>KR: save(hike)
    KF->>EE: emit(HikeCancelled)
    RF->>RR: findByHike(hikeId)
    RR-->>RF: registrations
    loop chaque inscription active (confirmée ou en attente)
        RF->>G: cancel(now)
        RF->>RR: save(r)
        RF->>EE: emit(RegistrationCancelled)
    end
```

### 6.10 Fermer une randonnée

**Niveau 1**

```mermaid
sequenceDiagram
    actor S as Planificateur (Système)
    participant UC as CloseHikeImpl
    participant KF as HikeFacade
    S->>UC: closeHike(hikeId)
    UC->>KF: closeHike(hikeId, now)
    alt randonnée ni ouverte ni complète, ou date limite non atteinte
        KF-->>UC: BusinessRuleException
        UC-->>S: false
    else
        UC-->>S: true
    end
```

**Niveau 2**

```mermaid
sequenceDiagram
    participant KF as HikeFacadeImpl
    participant KR as HikeRepository
    participant K as hike : Hike
    participant EE as DomainEventEmitter
    KF->>KR: find(hikeId)
    KR-->>KF: hike
    KF->>K: close(now)
    Note over K: OPEN ou FULL → CLOSED, transition consignée par le Système
    KF->>KR: save(hike)
    KF->>EE: emit(HikeClosed)
```

### 6.11 Envoyer les rappels de randonnée

**Niveau 1**

```mermaid
sequenceDiagram
    actor S as Planificateur (Système)
    participant UC as SendHikeReminderImpl
    participant KF as HikeFacade
    participant WS as WeatherService
    participant RF as RegistrationFacade
    participant HF as HikerFacade
    participant NF as NotificationFacade
    participant ES as EmailService
    S->>UC: sendHikeReminders(hikeId)
    UC->>KF: getHike(hikeId)
    KF-->>UC: hike
    UC->>KF: markReminderSent(hikeId, now)
    alt annulée, commencée ou rappel déjà envoyé
        KF-->>UC: BusinessRuleException
        UC-->>S: false
    else
        UC->>WS: forecastAt(latitude, longitude, date)
        alt service disponible
            WS-->>UC: forecast
        else indisponible
            WS-->>UC: exception (forecast = null)
        end
        UC->>RF: confirmedRegistrations(hikeId)
        RF-->>UC: inscriptions confirmées
        loop pour chaque inscription confirmée
            UC->>HF: getHiker(hikerId)
            HF-->>UC: hiker
            UC->>NF: prepareReminder(recipient, HikeReminderDetails, forecast, now)
            NF-->>UC: notification
            Note over UC,ES: N – Envoyer une notification (6.12)
        end
        UC-->>S: true
    end
```

**Niveau 2**

```mermaid
sequenceDiagram
    participant KF as HikeFacadeImpl
    participant KR as HikeRepository
    participant K as hike : Hike
    participant RF as RegistrationFacadeImpl
    participant RR as RegistrationRepository
    participant NF as NotificationFacadeImpl
    participant MC as MessageComposer
    participant EE as DomainEventEmitter
    KF->>KR: find(hikeId)
    KR-->>KF: hike
    KF->>K: markReminderSent(now)
    KF->>KR: save(hike)
    KF->>EE: emit(HikeReminderSent)
    RF->>RR: findByHike(hikeId)
    RR-->>RF: registrations (filtre CONFIRMED)
    NF->>MC: reminder(recipient, details, forecast)
    Note over MC: date, heure, sentier, point de départ, avertissement si pluie ou neige
    MC-->>NF: MessageContent
```

### 6.12 Sous-réalisation commune N – Envoyer une notification

**Niveau 1** (dans la commande)

```mermaid
sequenceDiagram
    participant UC as Commande
    participant NF as NotificationFacade
    participant ES as EmailService
    UC->>NF: prepareXxx(recipient, …, now)
    NF-->>UC: notification
    UC->>ES: send(recipient.email, subject, body)
    UC->>NF: markSent(notification.id, now)
```

**Niveau 2** (dans la façade Notifications)

```mermaid
sequenceDiagram
    participant NF as NotificationFacadeImpl
    participant MC as MessageComposer
    participant Fac as NotificationFactory
    participant NR as NotificationRepository
    participant N as n : Notification
    participant EE as DomainEventEmitter
    NF->>MC: compose(recipient, …)
    MC-->>NF: MessageContent
    NF->>Fac: createNotification(recipient, type, content, now)
    Fac-->>NF: n
    NF->>NR: save(n)
    NF->>EE: emit(NotificationPrepared)
    Note over NF: … EmailService.send(…) par la commande …
    NF->>NR: find(notificationId)
    NR-->>NF: n
    NF->>N: markSent(now)
    NF->>NR: save(n)
    NF->>EE: emit(NotificationSent)
```

---

## 7. Déclaration d'utilisation de l'IA générative

L'équipe a utilisé **Claude (Anthropic)** comme assistant pour ce livrable :

* écrire une première version du code du domaine, des implémentations de commandes, des définitions d'étapes Cucumber, des stubs et du workflow GitHub Actions ;

L'équipe a relu, corrigé et validé tout le contenu produit, vérifié que les diagrammes correspondent au code et exécuté les contrats avec `./gradlew test`. L'équipe reste responsable de l'ensemble du livrable.

---

## 8. Références

1. SEG 3502, automne 2026 — énoncés des livrables 1 et 2, et document d'exigences CAR-Req-01 du club Cairn.
2. SEG3102Fall2026, `auction-system-tutorials`, branche `uc_realization` (exemple de réalisation de cas d'utilisation et de contrats exécutables). https://github.com/SEG3102Fall2026/auction-system-tutorials
3. E. Evans, *Domain-Driven Design: Tackling Complexity in the Heart of Software*, Addison-Wesley, 2003.
4. V. Vernon, *Implementing Domain-Driven Design*, Addison-Wesley, 2013.
5. Cucumber, *Cucumber Expressions* et *JUnit Platform Engine*. https://cucumber.io/docs/cucumber/cucumber-expressions/
6. Mermaid, *Class diagrams* et *Sequence diagrams*. https://mermaid.js.org/
7. GitHub, *Manually running a workflow* (`workflow_dispatch`). https://docs.github.com/actions
8. Commission de la capitale nationale (CCN), jeu de données ouvert des sentiers (ArcGIS).

---

## Annexe — Bonus : intégration continue

Le workflow `.github/workflows/contrats.yml` compile le projet et exécute les contrats (`./gradlew test`). Il se déclenche **seulement manuellement** (`workflow_dispatch`, onglet *Actions* > *Contrats Cucumber* > *Run workflow*) et a des délais d'expiration (15 min pour la tâche, 10 min pour l'étape des tests).

| Exécution | Lien |
| --- | --- |
| Première exécution : tous les contrats échouent (implémentations vides, commit « Livrable 2 (TDD) ») | _À compléter : https://github.com/yahyabensalihuott1/car-hms/actions/runs/48466904833 |
| Exécution où tous les tests réussissent | _À compléter : https://github.com/yahyabensalihuott1/car-hms/actions/runs/48467350565 |
