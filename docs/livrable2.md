<div align="center">

# CAR-HMS — Système de gestion des événements de randonnée du Cairn

## Livrable 2 : Modélisation et implémentation du domaine

**Équipe CairnTech (Équipe 12)**

</div>

---

## 1. Page couverture

| Élément | Information |
|---|---|
| **Équipe** | CairnTech (Équipe 12) |
| **Produit / Projet** | CAR-HMS (Cairn Hiking Management System) |
| **Numéro du livrable** | Livrable 2 : Domaine |
| **Date** | Décembre 2026 |
| **Cours** | SEG 3502 — Architecture et conception logicielle (Automne 2026, Université d'Ottawa) |
| **Professeurs** | Prof. Boqi Chen et Prof. Kalonji Kalala |
| **Dépôt GitHub** | https://github.com/Anwarito-lbd/SEG3502-CairnTech-CAR-HMS |

| Membre | Numéro d'étudiant | Nom d'utilisateur GitHub |
|---|---|---|
| Anwar | 300254189 | `Anwarito-lbd` |
| Manassé | 300268472 | `mxnsbiaya` |

---

## 2. Sommaire exécutif

**Objet.** Ce document présente la conception tactique orientée domaine (DDD) du système CAR-HMS, comprenant les hypothèses et décisions de conception, les diagrammes de classes UML par sous-domaine et les diagrammes de séquence (niveaux 1 et 2) réalisant les cas d'utilisation.

**Lecteurs visés.** Le corps enseignant et les correcteurs du cours SEG 3502, la dirigeante du Club Cairn (Mme Ava Kami) ainsi que l'équipe de maintenance bénévole (M. Rio Valden).

**Résumé.** Le domaine métier est structuré autour de cinq sous-domaines opérationnels (`hike`, `trail`, `member`, `identity`, `notification`) communiquant exclusivement par identifiants UUID et façades ; les neuf cas d'utilisation requis (UC01 à UC09, incluant l'ouverture de compte dans UC06) sont modélisés en niveaux 1 et 2, implémentés en Kotlin et vérifiés par 30 scénarios Cucumber (182 étapes) ainsi que 15 tests unitaires de domaine exécutés via `./gradlew test` et GitHub Actions (TDD).

---

## 3. Description de l'équipe et des rôles

| Membre | Rôles principaux | Tâches effectuées pour le livrable 2 | Heures | Part |
|---|---|---|---|---|
| **Anwar** (`Anwarito-lbd`) | Architecte du domaine (Cœur & Sentiers) et intégration | Conception complète des sous-domaines `hike` et `trail` (diagrammes de classes, agrégats, invariants) ; formulation des hypothèses H01–H09 ; diagrammes de séquence niveaux 1 et 2 pour UC01, UC02, UC03, UC04, UC08 et UC09 ; harmonisation des frontières, pilotage de l'implémentation Kotlin, des contrats Cucumber et du workflow CI/TDD GitHub Actions. | ~25 h | 50 % |
| **Manassé** (`mxnsbiaya`) | Architecte du domaine (Membres, Identité & Notifications) et AQ | Conception complète des sous-domaines `member`, `identity` et `notification` (diagrammes de classes, agrégats, événements) ; formulation des hypothèses HM01–HM10 ; diagrammes de séquence niveaux 1 et 2 pour UC05, UC06 (incluant l'ouverture de compte) et UC07 ; diagramme d'intégration inter-agrégats ; documentation des invariants (`README.md`), tests unitaires AQ (`MemberIdentityNotificationTest.kt`), validation des contrats `.feature` et relecture du rapport. | ~25 h | 50 % |

**Répartition du travail.** La conception a été réalisée sans IA par les deux membres de manière équilibrée (50 % / 50 %), chacun prenant la responsabilité complète de ses sous-domaines, hypothèses et réalisations de cas d'utilisation, suivie d'une harmonisation conjointe des interfaces (`MemberFacade`, `TrailFacade`, `NotificationFacade`, `IdentityFacade`, `HikeFacade`) et des événements de domaine.

---

## 4. Hypothèses et décisions de conception

### 4.1 Hypothèses reprises du livrable 1

- Niveaux ordonnés strictement : `BEGINNER (1) < INTERMEDIATE (2) < ADVANCED (3) < EXPERT (4)` ; règle d'inscription `D ≤ L + 1`.
- Contrôle de certification de l'organisateur à la création (UC01) et au rappel J-1 (UC09) ; suspension `SUSPENDED_NO_LEADER` et alerte administrative si la certification est invalide à J-1.
- Clôture automatique à l'échéance avec `LocalDateTime` dans le fuseau officiel d'Ottawa-Gatineau (`America/Toronto`).
- À la fermeture (`CLOSED`), les inscriptions en liste d'attente passent à `WAITLIST_EXPIRED` et les membres concernés sont avisés par courriel.
- Cache local en lecture seule des données de sentiers de la CCN pour assurer la tolérance aux pannes externes.
- Politique météo non bloquante : pluie ou neige prévue génère un avertissement dans le courriel de rappel ; en cas d'indisponibilité du service météo, le rappel est expédié sans avertissement.
- Annulation globale possible même après fermeture et avant départ ; une baisse du niveau d'habileté ne supprime pas les réservations acquises (un avertissement est envoyé).

### 4.2 Hypothèses formulées pour `hike` et `trail` (Anwar)

| ID | Hypothèse |
|---|---|
| **H01** | Les identifiants internes sont des `UUID` ; `nccId` (identifiant officiel CCN) est conservé séparément sur `Trail`. |
| **H02** | La capacité maximale est strictement positive ; la date limite d'inscription est strictement antérieure au départ et au plus 14 jours avant celui-ci ; la création a lieu avant l'échéance. |
| **H03** | Un membre ne peut détenir qu'une seule inscription active (`CONFIRMED` ou `WAITLISTED`) par randonnée ; une réinscription après annulation reste possible avant l'échéance. |
| **H04** | Un ordre séquentiel (`registrationOrder`) départage de façon déterministe les inscriptions simultanées en file FIFO ; les modifications de l'agrégat `Hike` sont atomiques. |
| **H05** | La difficulté et les coordonnées GPS du sentier sont copiées (instantané) dans la randonnée au moment de sa création ; les saisons d'ouverture (`OpeningSeason`) sont récurrentes (`MonthDay`) et le stationnement est facultatif. |
| **H06** | Les inscriptions expirées (`WAITLIST_EXPIRED`) restent historiques et ne sont pas modifiées lors d'une annulation globale ultérieure. |
| **H07** | Si la certification du chef de randonnée est invalide à J-1, la randonnée passe à `SUSPENDED_NO_LEADER`, l'administrateur est alerté et le rappel normal aux participants est différé jusqu'à résolution. |
| **H08** | Les événements de domaine sont publiés uniquement après persistance réussie (patron outbox transactionnelle prévu au livrable 3) ; les notifications possèdent leur propre suivi et évitent les doublons. |
| **H09** | J-1 est interprété comme la journée civile précédant le départ, avec exécution planifiée. |

### 4.3 Hypothèses formulées pour `member`, `identity` et `notification` (Manassé)

| ID | Hypothèse |
|---|---|
| **HM01** | Chaque membre possède un identifiant `UUID` unique. |
| **HM02** | Un membre possède au maximum un compte utilisateur (`Account`). |
| **HM03** | Un membre possède au maximum une certification courante de chef de randonnée (`LeaderCertification`). |
| **HM04** | Le code d'invitation (`InvitationCode`) constitue un agrégat indépendant dans `identity`, avec son propre cycle de vie (émis puis utilisé). |
| **HM05** | L'ouverture du compte (`openAccount`) est une opération interne à l'inscription du randonneur (UC06) et non un cas d'utilisation indépendant. |
| **HM06** | Les notifications (`Notification`) possèdent un identifiant propre et un statut d'envoi (`PENDING`, `SENT`, `FAILED`). |
| **HM07** | Les informations personnelles (`member`) sont séparées des informations d'authentification (`identity`), reliées uniquement par `memberId`. |
| **HM08** | Les événements de domaine sont publiés après validation de la persistance. |
| **HM09** | Une notification peut être indépendante d'une randonnée (`hikeId` optionnel, multiplicité `0..1`). |
| **HM10** | La création du membre, l'ouverture du compte et la consommation du code d'invitation restent atomiquement cohérentes en cas d'échec. |

### 4.4 Décisions de conception tactique et alignement avec le livrable 1

- **Agrégats et frontières.** Six racines d'agrégats structurent le domaine : `Hike` (contenant l'entité interne `Registration`), `Trail`, `Member` (contenant l'entité interne `LeaderCertification`), `Account`, `InvitationCode` et `Notification`. Toutes les références inter-agrégats sont exclusivement des identifiants `UUID` (`trailId`, `hikeLeaderId`, `memberId`, `recipientId`, `hikeId`).
- **Liste d'attente dérivée.** La file d'attente FIFO n'est pas une entité distincte : elle est dérivée des `Registration` au statut `WAITLISTED` de `Hike`, triées par `registrationOrder`.
- **Échelles `DifficultyLevel` et `SkillLevel`.** `DifficultyLevel` (dans `trail`/`hike`) et `SkillLevel` (dans `member`) partagent exactement la même échelle ordinale 1 à 4 (`BEGINNER` à `EXPERT`), permettant d'appliquer proprement `D ≤ L + 1` et `niveau certifié ≥ D` sans coupler les agrégats.
- **Façades, fabriques, dépôts et services extérieurs.** Chaque sous-domaine expose ses opérations par une façade (`HikeFacade`, `TrailFacade`, `MemberFacade`, `IdentityFacade`, `NotificationFacade`). Les fabriques et dépôts sont des interfaces dans le domaine dont les implémentations pour ce livrable sont des stubs en mémoire dans `src/test`. Les ports extérieurs (`DomainEventPublisher`, `EmailService`, `WeatherPort`) résident dans `application.services`.
- **Portée du sous-domaine `reporting` (UC12).** Conformément à l'énoncé du livrable 2 qui exclut `Se connecter` (UC10), `Se déconnecter` (UC11) et `Générer le rapport d'utilisation des sentiers` (UC12) des réalisations, le modèle tactique du livrable 2 porte sur les cinq sous-domaines opérationnels `hike`, `trail`, `member`, `identity` et `notification`. Le sous-domaine analytique `reporting` sera branché au livrable 3 sur les données persistées de `Hike` et `Trail`.
- **Ajustements apportés aux contrats du livrable 1.**
  1. Dans `browse_hikes.feature`, la randonnée « Crête des Pins » ayant `0` place restante est corrigée au statut `FULL` (elle était `OPEN` au livrable 1, ce qui contredisait l'invariant de capacité).
  2. Des assertions explicites de vérification des événements de domaine émis ont été ajoutées aux scénarios modifiant l'état.
  3. Cinq scénarios complémentaires issus de nos conceptions ont été ajoutés aux fichiers `.feature` : expiration de la liste d'attente à la fermeture (`WAITLIST_EXPIRED`), refus d'un mineur sans tuteur légal et ouverture du compte `HIKER`, abaissement du niveau d'habileté avec conservation de l'inscription et avertissement (`SkillLevelChanged`), refus d'annulation globale par un membre non autorisé, et suspension `SUSPENDED_NO_LEADER` avec alerte administrative lorsque la certification est expirée à J-1.
  4. `HikeFacade` expose à la fois `sendHikeReminder(hikeId)` (pour le DTO `SendHikeReminderDto` du livrable 1) et `sendHikeRemindersForDate(date)` (pour l'exécution planifiée par date J-1 décrite dans UC09).

---

## 5. Modèle du domaine

**Conventions UML.** Dans les diagrammes de classes ci-dessous :
- Les stéréotypes `<<AggregateRoot>>`, `<<Entity>>`, `<<ValueObject>>` et `<<enumeration>>` (objet-valeur énuméré) classent chaque concept.
- Les associations internes à un agrégat sont modélisées comme des **agrégations UML (`o--`, losange vide)** conformément aux consignes du livrable.
- Les associations entre agrégats distincts sont modélisées comme des **références par identifiant (`UUID`)** indiquées par une dépendance pointillée (`..>`) portant le nom de l'attribut d'identifiant.
- Toutes les associations affichent leurs multiplicités.

### 5.1 Sous-domaine cœur : `hike` (Anwar)

`Hike` est la racine d'agrégat qui garantit la capacité, les transitions de cycle de vie et la file d'attente FIFO. `Registration` est une entité interne identifiée.

| Concept | Type DDD |
|---|---|
| `Hike` | Entité / Racine d'agrégat (`<<AggregateRoot>>`) |
| `Registration` | Entité interne (`<<Entity>>`) |
| `HikeSchedule`, `Capacity`, `MeetingPoint`, `CancellationReason` | Objets-valeurs (`<<ValueObject>>`) |
| `HikeStatus`, `RegistrationStatus`, `DifficultyLevel` | Énumérations (`<<enumeration>>` / objets-valeurs) |
| `HikeFacade`, `HikeFactory`, `RegistrationFactory`, `HikeRepository`, `HikeEligibilityService` | Éléments tactiques (`domain.hike`) |

*Figure 5.1 — Sous-domaine cœur `hike` : modèle du domaine (agrégat `Hike` et associations)*

```mermaid
classDiagram
    namespace AgregatHike {
        class Hike {
            <<AggregateRoot>>
            +UUID id
            +UUID trailId
            +UUID hikeLeaderId
            +String title
            +String description
            +DifficultyLevel difficulty
            +HikeStatus status
            +String? closedBy
            +UUID? cancelledById
            +initializeAndValidate(now)
            +validateSignUp(member, now)
            +signUp(registration, now) SignUpOutcome
            +cancelSignUp(memberId, now) CancelSignUpOutcome
            +close(actor, now) List~Registration~
            +cancel(actorId, isAdmin, reason, now) List~Registration~
            +suspendNoLeader()
            +getAvailablePlaces() Int
        }
        class Registration {
            <<Entity>>
            +UUID id
            +UUID memberId
            +LocalDateTime registeredAt
            +Long registrationOrder
            +RegistrationStatus status
            +confirm()
            +cancel()
            +expire()
        }
        class HikeSchedule {
            <<ValueObject>>
            +LocalDateTime startDateTime
            +LocalDateTime registrationDeadline
            +Duration duration
            +isDeadlinePassed(now) Boolean
        }
        class Capacity {
            <<ValueObject>>
            +Int maximumParticipants
        }
        class MeetingPoint {
            <<ValueObject>>
            +Double latitude
            +Double longitude
        }
        class CancellationReason {
            <<ValueObject>>
            +String description
        }
    }
    class HikeStatus {
        <<enumeration>>
        OPEN
        FULL
        CLOSED
        CANCELLED
        COMPLETED
        SUSPENDED_NO_LEADER
    }
    class RegistrationStatus {
        <<enumeration>>
        CONFIRMED
        WAITLISTED
        CANCELLED
        WAITLIST_EXPIRED
    }
    class DifficultyLevel {
        <<enumeration>>
        BEGINNER
        INTERMEDIATE
        ADVANCED
        EXPERT
    }
    Hike "1" o-- "0..*" Registration
    Hike "1" o-- "1" HikeSchedule
    Hike "1" o-- "1" Capacity
    Hike "1" o-- "1" MeetingPoint
    Hike "1" o-- "0..1" CancellationReason
    Hike "0..*" --> "1" HikeStatus
    Hike "0..*" --> "1" DifficultyLevel
    Registration "0..*" --> "1" RegistrationStatus
```

**Invariants maintenus par `Hike` :** capacité confirmée jamais dépassée ; statut `OPEN` à la création et `FULL` lorsque toutes les places sont prises (avant clôture) ; ordre FIFO par `registrationOrder` ; difficulté `D ≤ L + 1` à l'inscription ; aucune inscription ni annulation individuelle après échéance ou fermeture ; aucun repêchage après fermeture ; annulation globale autorisée avant le départ avec motif obligatoire ; capacité strictement positive ; une seule inscription active par membre et par randonnée.

### 5.2 Sous-domaine de support : `trail` (Anwar)

`Trail` est une racine d'agrégat de support représentant le cache local en lecture seule des sentiers officiels de la CCN.

| Concept | Type DDD |
|---|---|
| `Trail` | Entité / Racine d'agrégat (`<<AggregateRoot>>`) |
| `OpeningSeason`, `GeoCoordinates`, `ParkingInformation` | Objets-valeurs (`<<ValueObject>>`) |
| `SurfaceType`, `DifficultyLevel` | Énumérations (`<<enumeration>>` / objets-valeurs) |
| `TrailFacade`, `TrailFactory`, `TrailRepository` | Éléments tactiques (`domain.trail`) |

*Figure 5.2 — Sous-domaine de support `trail` : modèle du domaine (agrégat `Trail` et cache CCN)*

```mermaid
classDiagram
    namespace AgregatTrail {
        class Trail {
            <<AggregateRoot>>
            +UUID id
            +String nccId
            +String name
            +DifficultyLevel difficulty
            +SurfaceType surface
            +Boolean hikingAllowed
            +isOpenOn(date) Boolean
        }
        class OpeningSeason {
            <<ValueObject>>
            +MonthDay start
            +MonthDay end
            +contains(date) Boolean
        }
        class GeoCoordinates {
            <<ValueObject>>
            +Double latitude
            +Double longitude
        }
        class ParkingInformation {
            <<ValueObject>>
            +String description
        }
    }
    class SurfaceType {
        <<enumeration>>
        PAVED
        GRAVEL
        NATURAL
        MIXED
        UNKNOWN
    }
    class DifficultyLevel {
        <<enumeration>>
        BEGINNER
        INTERMEDIATE
        ADVANCED
        EXPERT
    }
    Trail "1" o-- "1..*" OpeningSeason
    Trail "1" o-- "1" GeoCoordinates
    Trail "1" o-- "0..1" ParkingInformation
    Trail "0..*" --> "1" SurfaceType
    Trail "0..*" --> "1" DifficultyLevel
```

### 5.3 Sous-domaine de support : `member` (Manassé)

`Member` est la racine d'agrégat responsable du profil, du statut d'adhésion, de la décharge de responsabilité et de la certification courante de chef de randonnée (`LeaderCertification`).

| Concept | Type DDD |
|---|---|
| `Member` | Entité / Racine d'agrégat (`<<AggregateRoot>>`) |
| `LeaderCertification` | Entité interne (`<<Entity>>`) |
| `Address`, `EmergencyContact`, `LegalGuardian`, `LiabilityWaiver`, `MemberEligibility` | Objets-valeurs (`<<ValueObject>>`) |
| `MembershipStatus`, `SkillLevel` | Énumérations (`<<enumeration>>` / objets-valeurs) |
| `MemberFacade`, `MemberFactory`, `CertificationFactory`, `MemberRepository`, `MemberRegistrationPolicy` | Éléments tactiques (`domain.member`) |

*Figure 5.3 — Sous-domaine de support `member` : modèle du domaine (agrégat `Member` et certification)*

```mermaid
classDiagram
    namespace AgregatMember {
        class Member {
            <<AggregateRoot>>
            +UUID id
            +String firstName
            +String lastName
            +LocalDate birthDate
            +String email
            +String phone
            +MembershipStatus status
            +SkillLevel skillLevel
            +updateProfile() Boolean
            +updateMembershipStatus(newStatus)
            +assignCertification(certification)
            +isActive() Boolean
            +fullName() String
        }
        class Address {
            <<ValueObject>>
            +String street
            +String city
            +String province
            +String postalCode
        }
        class EmergencyContact {
            <<ValueObject>>
            +String name
            +String phone
        }
        class LegalGuardian {
            <<ValueObject>>
            +String name
        }
        class LiabilityWaiver {
            <<ValueObject>>
            +LocalDateTime acceptedAt
        }
        class LeaderCertification {
            <<Entity>>
            +String certificationNumber
            +LocalDate issuedAt
            +LocalDate expiresAt
            +SkillLevel maximumLevel
            +UUID? approvedBy
            +isValidOn(date) Boolean
        }
    }
    class MembershipStatus {
        <<enumeration>>
        ACTIVE
        EXPIRED
        SUSPENDED
    }
    class SkillLevel {
        <<enumeration>>
        BEGINNER
        INTERMEDIATE
        ADVANCED
        EXPERT
    }
    Member "1" o-- "1" Address
    Member "1" o-- "1" EmergencyContact
    Member "1" o-- "0..1" LegalGuardian
    Member "1" o-- "1" LiabilityWaiver
    Member "1" o-- "0..1" LeaderCertification
    Member "0..*" --> "1" MembershipStatus
    Member "0..*" --> "1" SkillLevel
    LeaderCertification "0..*" --> "1" SkillLevel
```

**Invariants maintenus par `Member` et `LeaderCertification` :** prénom, nom, téléphone, adresse (rue non vide) et contact d'urgence (nom et téléphone non vides) obligatoires ; courriel valide et unique ; acceptation de la décharge de responsabilité (`LiabilityWaiver`) obligatoire à l'inscription ; date de naissance non future et tuteur légal (`LegalGuardian`) obligatoire pour tout membre mineur (< 18 ans) ; au plus une certification courante par membre (HM03) dont le numéro est non vide et `expiresAt` strictement postérieure à `issuedAt` (et non expirée lors de son attribution par un administrateur) ; modification du statut d'adhésion et attribution de certification réservées à un administrateur.

### 5.4 Sous-domaine générique : `identity` (Manassé)

Le compte utilisateur (`Account`) est séparé du membre et le référence par `memberId`. Le code d'invitation (`InvitationCode`) constitue un agrégat indépendant.

| Concept | Type DDD |
|---|---|
| `Account`, `InvitationCode` | Entités / Racines d'agrégats (`<<AggregateRoot>>`) |
| `PasswordHash` | Objet-valeur (`<<ValueObject>>`) |
| `Role` | Énumération (`<<enumeration>>` / objet-valeur) |
| `IdentityFacade`, `AccountFactory`, `InvitationCodeFactory`, `AccountRepository`, `InvitationRepository` | Éléments tactiques (`domain.identity`) |

*Figure 5.4 — Sous-domaine générique `identity` : modèle du domaine (agrégats `Account` et `InvitationCode`)*

```mermaid
classDiagram
    namespace AgregatAccount {
        class Account {
            <<AggregateRoot>>
            +UUID id
            +UUID memberId
            +String email
            +Boolean active
            +activate()
            +assignRole(role)
            +hasRole(role) Boolean
        }
        class PasswordHash {
            <<ValueObject>>
            +String hash
        }
    }
    namespace AgregatInvitationCode {
        class InvitationCode {
            <<AggregateRoot>>
            +UUID id
            +String code
            +String email
            +LocalDateTime issuedAt
            +Boolean used
            +isValid(email) Boolean
            +markAsUsed()
        }
    }
    class Role {
        <<enumeration>>
        HIKER
        HIKE_LEADER
        ADMIN
    }
    Account "1" o-- "1" PasswordHash
    Account "0..*" --> "1..*" Role
```

**Invariants maintenus par `Account` et `InvitationCode` :** séparation stricte entre profil personnel (`Member`) et authentification (`Account`), reliés uniquement par `memberId` (HM07) avec au plus un compte par membre (HM02) et unicité du courriel ; courriel valide et empreinte `PasswordHash` non vide obligatoires ; tout `Account` doit détenir au moins un `Role` (`HIKER` attribué par défaut à l'ouverture, `HIKE_LEADER` ajouté lors de la certification) ; un `InvitationCode` possède un code non vide lié à un courriel valide (comparaison insensible à la casse), est à usage unique (`used` passe irréversiblement de `false` à `true`) et toute tentative de réutilisation lève une `DomainException` (HM04).

### 5.5 Sous-domaine générique : `notification` (Manassé)

`Notification` est modélisée comme racine d'agrégat indépendante référençant le destinataire (`recipientId`) et facultativement la randonnée (`hikeId`) par identifiants UUID.

| Concept | Type DDD |
|---|---|
| `Notification` | Entité / Racine d'agrégat (`<<AggregateRoot>>`) |
| `EmailMessage`, `WeatherForecast` | Objets-valeurs (`<<ValueObject>>`) |
| `NotificationType`, `NotificationStatus` | Énumérations (`<<enumeration>>` / objets-valeurs) |
| `NotificationFacade`, `NotificationFactory`, `NotificationRepository`, `NotificationMessageComposer` | Éléments tactiques (`domain.notification`) |

*Figure 5.5 — Sous-domaine générique `notification` : modèle du domaine (agrégat `Notification` et météo)*

```mermaid
classDiagram
    namespace AgregatNotification {
        class Notification {
            <<AggregateRoot>>
            +UUID id
            +UUID recipientId
            +UUID? hikeId
            +NotificationType type
            +NotificationStatus status
            +LocalDateTime createdAt
            +LocalDateTime? sentAt
            +markAsSent(sentTime)
            +markAsFailed()
        }
        class EmailMessage {
            <<ValueObject>>
            +String recipientEmail
            +String subject
            +String body
        }
        class WeatherForecast {
            <<ValueObject>>
            +LocalDateTime forecastAt
            +Boolean rainExpected
            +Boolean snowExpected
            +String summary
            +hasWarning() Boolean
        }
    }
    class NotificationType {
        <<enumeration>>
        REGISTRATION_CONFIRMED
        WAITLISTED
        WAITLIST_EXPIRED
        WAITLIST_PROMOTED
        HIKE_CANCELLED
        HIKE_REMINDER
        CERTIFICATION_ALERT
        SKILL_LEVEL_WARNING
    }
    class NotificationStatus {
        <<enumeration>>
        PENDING
        SENT
        FAILED
    }
    Notification "1" o-- "1" EmailMessage
    Notification "1" o-- "0..1" WeatherForecast
    Notification "0..*" --> "1" NotificationType
    Notification "0..*" --> "1" NotificationStatus
```

**Invariants maintenus par `Notification` :** identifiant `UUID` propre, statut initial `PENDING` avec `sentAt = null`, transition vers `SENT` (horodatant `sentAt`) ou vers `FAILED` (conservant `sentAt = null`) suivie de la publication de `NotificationSent` ou `NotificationFailed` après persistance (HM06, HM08) ; `hikeId` facultatif (`0..1`) pour permettre des notifications indépendantes d'une randonnée (HM09) ; `EmailMessage` exige un courriel destinataire valide ainsi qu'un objet et un corps non vides ; `WeatherForecast.hasWarning()` est vrai dès que `rainExpected` ou `snowExpected` est vrai, tandis qu'une indisponibilité du service météo n'empêche jamais l'envoi du rappel.

### 5.6 Frontières des agrégats et vue d'intégration globale (Anwar & Manassé)

Les associations inter-agrégats sont exclusivement portées par des identifiants `UUID`, sans possession directe d'objets externes.

*Figure 5.6 — Vue d'intégration globale : frontières des agrégats et références par identifiant UUID*

```mermaid
classDiagram
    direction LR
    namespace member {
        class Member {
            <<AggregateRoot>>
            +UUID id
        }
    }
    namespace identity {
        class Account {
            <<AggregateRoot>>
            +UUID id
            +UUID memberId
        }
        class InvitationCode {
            <<AggregateRoot>>
            +UUID id
            +String code
        }
    }
    namespace hike {
        class Hike {
            <<AggregateRoot>>
            +UUID id
            +UUID hikeLeaderId
            +UUID trailId
        }
        class Registration {
            <<Entity>>
            +UUID id
            +UUID memberId
        }
    }
    namespace trail {
        class Trail {
            <<AggregateRoot>>
            +UUID id
        }
    }
    namespace notification {
        class Notification {
            <<AggregateRoot>>
            +UUID id
            +UUID recipientId
            +UUID? hikeId
        }
    }
    Hike "1" o-- "0..*" Registration
    Hike "0..*" ..> "1" Member : hikeLeaderId
    Hike "0..*" ..> "1" Trail : trailId
    Registration "0..*" ..> "1" Member : memberId
    Account "0..1" ..> "1" Member : memberId
    Notification "0..*" ..> "1" Member : recipientId
    Notification "0..*" ..> "0..1" Hike : hikeId
```

### 5.7 Catalogue des événements de domaine

| Sous-domaine | Événement | Changement d'état (postcondition) | Cas d'utilisation |
|---|---|---|---|
| `hike` | `HikeCreated` | Randonnée créée à l'état `OPEN` | UC01 |
| `hike` | `HikeClosed` | Randonnée passée à `CLOSED` avec auteur de fermeture | UC02 |
| `hike` | `RegistrationWaitlistExpired` | Inscription `WAITLISTED` passée à `WAITLIST_EXPIRED` | UC02 |
| `hike` | `RegistrationConfirmed` | Inscription créée à l'état `CONFIRMED` | UC03 |
| `hike` | `RegistrationWaitlisted` | Inscription ajoutée en file FIFO (`WAITLISTED`) | UC03 |
| `hike` | `HikeFull` | Dernière place prise, randonnée passée à `FULL` | UC03 |
| `hike` | `RegistrationCancelled` | Inscription active passée à `CANCELLED` | UC04, UC08 |
| `hike` | `RegistrationPromoted` | Première inscription FIFO promue à `CONFIRMED` | UC04 |
| `hike` | `HikeReopened` | Randonnée `FULL` rouverte à `OPEN` (file vide) | UC04 |
| `hike` | `HikeCancelled` | Randonnée annulée globalement (`CANCELLED`) avec motif | UC08 |
| `hike` | `HikeSuspendedNoLeader` | Randonnée suspendue (`SUSPENDED_NO_LEADER`, certification invalide à J-1) | UC09 |
| `member` | `MemberRegistered` | Membre enregistré avec adhésion `ACTIVE` | UC06 |
| `member` | `MemberProfileUpdated` | Profil personnel du membre mis à jour | UC07 |
| `member` | `MembershipStatusChanged` | Statut d'adhésion modifié par un administrateur | UC07 |
| `member` | `SkillLevelChanged` | Niveau d'habileté modifié (avec avertissement si baisse) | UC07 |
| `member` | `LeaderCertificationAssigned` | Certification de chef de randonnée attribuée par un administrateur | UC07 |
| `identity` | `AccountOpened` | Compte utilisateur ouvert avec rôle `HIKER` | UC06 (`openAccount`) |
| `identity` | `InvitationCodeUsed` | Code d'invitation à usage unique marqué utilisé | UC06 (`openAccount`) |
| `notification` | `NotificationSent` | Courriel transmis avec succès (`SENT`) | UC02, UC03, UC04, UC07, UC08, UC09 |
| `notification` | `NotificationFailed` | Échec d'envoi de notification consigné (`FAILED`) | Tous envois |
| `notification` | `ReminderSent` | Rappel J-1 expédié aux participants confirmés | UC09 |

---

## 6. Réalisations de cas d'utilisation

Tous les cas d'utilisation requis (UC01 à UC09, excluant UC10 Se connecter, UC11 Se déconnecter et UC12 Générer le rapport d'utilisation des sentiers) sont présentés en **Niveau 1** (interaction externe avec la couche application et les façades) et **Niveau 2** (collaboration interne des objets du domaine : façades, fabriques, dépôts, agrégats, services et publication d'événements).

| Cas d'utilisation | Interface (L1) | Implémentation | Événements de domaine émis |
|---|---|---|---|
| **UC01** Créer une randonnée | `CreateHike` | `CreateHikeImpl` | `HikeCreated` |
| **UC02** Fermer une randonnée | `CloseHike` | `CloseHikeImpl` | `HikeClosed`, `RegistrationWaitlistExpired`, `NotificationSent` |
| **UC03** S'inscrire à une randonnée | `SignUpForHike` | `SignUpForHikeImpl` | `RegistrationConfirmed` ou `RegistrationWaitlisted`, `HikeFull`, `NotificationSent` |
| **UC04** Annuler une inscription | `CancelSignUp` | `CancelSignUpImpl` | `RegistrationCancelled`, `RegistrationPromoted` ou `HikeReopened`, `NotificationSent` |
| **UC05** Parcourir les randonnées | `BrowseHikes` | `BrowseHikesImpl` | Aucun (requête en lecture seule) |
| **UC06** Enregistrer un randonneur (+ `openAccount`) | `RegisterHiker` | `RegisterHikerImpl` | `MemberRegistered`, `AccountOpened`, `InvitationCodeUsed` |
| **UC07** Mettre à jour un randonneur | `UpdateHiker` | `UpdateHikerImpl` | `MemberProfileUpdated`, `SkillLevelChanged`, `MembershipStatusChanged`, `LeaderCertificationAssigned`, `NotificationSent` |
| **UC08** Annuler une randonnée | `CancelHike` | `CancelHikeImpl` | `HikeCancelled`, `RegistrationCancelled`, `NotificationSent` |
| **UC09** Envoyer un rappel de randonnée | `SendHikeReminder` | `SendHikeReminderImpl` | `HikeSuspendedNoLeader` ou (`NotificationSent`, `ReminderSent`) |

### 6.1 UC01 — Créer une randonnée (Anwar)

Vérifie la certification active à la date du départ, le niveau maximal, l'autorisation et la saison d'ouverture du sentier CCN ainsi que la fenêtre de 2 semaines de la date limite.

#### Niveau 1 — Interaction externe

*UC01 — Créer une randonnée, réalisation de niveau 1*

```mermaid
sequenceDiagram
    autonumber
    actor A as Organisateur
    participant App as CreateHikeImpl
    participant F as HikeFacade
    A->>App: createHike(command)
    App->>F: createHike(command)
    F-->>App: hikeId / erreur métier
    App-->>A: hikeId / compte rendu
```

#### Niveau 2 — Réalisation interne

*UC01 — Créer une randonnée, réalisation de niveau 2*

```mermaid
sequenceDiagram
    autonumber
    participant F as HikeFacade
    participant M as MemberFacade
    participant T as TrailFacade
    participant S as HikeEligibilityService
    participant HF as HikeFactory
    participant H as Hike
    participant R as HikeRepository
    participant E as DomainEventPublisher
    F->>M: findMember(leaderId) & getLeaderCertification(leaderId)
    M-->>F: leader, certification
    F->>T: getTrailByIdentifier(trailId)
    T-->>F: trail (cache CCN)
    F->>S: validateCreation(leader, certification, trail, hikeDate)
    F->>HF: create(leaderId, trail, title, description, schedule, capacity, meetingPoint)
    HF-->>F: hike
    F->>H: initializeAndValidate(now)
    H-->>F: OPEN
    F->>R: save(hike)
    F->>E: publish(HikeCreated)
    F-->>F: retourner hikeId
```

**Événements de domaine :** `HikeCreated`.

---

### 6.2 UC02 — Fermer une randonnée (Anwar)

Fige les inscriptions confirmées, consigne le déclencheur (`closedBy`) et fait expirer les inscriptions en liste d'attente vers `WAITLIST_EXPIRED`.

#### Niveau 1 — Interaction externe

*UC02 — Fermer une randonnée, réalisation de niveau 1*

```mermaid
sequenceDiagram
    autonumber
    actor A as Planificateur / Administrateur
    participant App as CloseHikeImpl
    participant F as HikeFacade
    A->>App: closeHike(command)
    App->>F: closeHike(hikeId, actor)
    F-->>App: Boolean / erreur métier
    App-->>A: résultat / compte rendu
```

#### Niveau 2 — Réalisation interne

*UC02 — Fermer une randonnée, réalisation de niveau 2*

```mermaid
sequenceDiagram
    autonumber
    participant F as HikeFacade
    participant R as HikeRepository
    participant H as Hike
    participant E as DomainEventPublisher
    participant N as NotificationFacade
    F->>R: findById(hikeId)
    R-->>F: hike
    F->>H: close(actor, now)
    Note over H: vérifie OPEN/FULL et échéance atteinte
    loop Chaque inscription WAITLISTED
        H->>H: expire() vers WAITLIST_EXPIRED
    end
    H-->>F: inscriptions expirées
    F->>R: save(hike)
    F->>E: publish(HikeClosed)
    loop Chaque inscription expirée
        F->>E: publish(RegistrationWaitlistExpired)
        F->>N: notifyWaitlistExpired(memberId, email, hikeId, title)
    end
```

**Événements de domaine :** `HikeClosed`, `RegistrationWaitlistExpired`, `NotificationSent`.

---

### 6.3 UC03 — S'inscrire à une randonnée (Anwar)

Contrôle l'adhésion `ACTIVE`, la règle `D ≤ L + 1`, le statut `OPEN`/`FULL` et l'échéance. Crée une inscription confirmée ou en liste d'attente FIFO.

#### Niveau 1 — Interaction externe

*UC03 — S'inscrire à une randonnée, réalisation de niveau 1*

```mermaid
sequenceDiagram
    autonumber
    actor A as Randonneur
    participant App as SignUpForHikeImpl
    participant F as HikeFacade
    A->>App: signUpForHike(command)
    App->>F: signUpForHike(hikeId, memberId)
    F-->>App: SignUpOutcome / erreur métier
    App-->>A: SignUpResultDto / compte rendu
```

#### Niveau 2 — Réalisation interne

*UC03 — S'inscrire à une randonnée, réalisation de niveau 2*

```mermaid
sequenceDiagram
    autonumber
    participant F as HikeFacade
    participant M as MemberFacade
    participant R as HikeRepository
    participant RF as RegistrationFactory
    participant H as Hike
    participant E as DomainEventPublisher
    participant N as NotificationFacade
    F->>M: getEligibility(memberId)
    M-->>F: adhésion et niveau
    F->>R: findById(hikeId)
    R-->>F: hike
    F->>H: validateSignUp(member, now)
    F->>RF: create(memberId, now, order, initialStatus)
    RF-->>F: registration
    F->>H: signUp(registration, now)
    alt Place disponible
        H->>H: confirmer inscription (CONFIRMED)
        opt Dernière place prise
            H->>H: status = FULL
        end
    else Randonnée complète
        H->>H: ajouter en file FIFO (WAITLISTED)
    end
    H-->>F: SignUpOutcome
    F->>R: save(hike)
    F->>E: publish(RegistrationConfirmed ou RegistrationWaitlisted)
    opt Passage à FULL
        F->>E: publish(HikeFull)
    end
    F->>N: notifyConfirmationOrWaitlist(memberId, email, hikeId, title, confirmed, position)
```

**Événements de domaine :** `RegistrationConfirmed` ou `RegistrationWaitlisted`, `HikeFull` (optionnel), `NotificationSent`.

---

### 6.4 UC04 — Annuler une inscription (Anwar)

Annule l'inscription active avant la date limite. Si une place confirmée est libérée, promeut automatiquement la première inscription `WAITLISTED` en FIFO ou rouvre la randonnée à `OPEN`.

#### Niveau 1 — Interaction externe

*UC04 — Annuler une inscription, réalisation de niveau 1*

```mermaid
sequenceDiagram
    autonumber
    actor A as Randonneur
    participant App as CancelSignUpImpl
    participant F as HikeFacade
    A->>App: cancelSignUp(command)
    App->>F: cancelSignUp(hikeId, memberId)
    F-->>App: CancelSignUpOutcome / erreur métier
    App-->>A: Boolean / compte rendu
```

#### Niveau 2 — Réalisation interne

*UC04 — Annuler une inscription, réalisation de niveau 2*

```mermaid
sequenceDiagram
    autonumber
    participant F as HikeFacade
    participant R as HikeRepository
    participant H as Hike
    participant E as DomainEventPublisher
    participant N as NotificationFacade
    F->>R: findById(hikeId)
    R-->>F: hike
    F->>H: cancelSignUp(memberId, now)
    H->>H: annuler inscription active (CANCELLED)
    alt Place confirmée libérée et liste d'attente non vide
        H->>H: promote premier WAITLISTED vers CONFIRMED
    else Place confirmée libérée et liste d'attente vide
        H->>H: basculer FULL vers OPEN
    else Inscription en attente annulée
        H->>H: retirer de la file active
    end
    H-->>F: CancelSignUpOutcome
    F->>R: save(hike)
    F->>E: publish(RegistrationCancelled)
    opt Repêchage effectué
        F->>E: publish(RegistrationPromoted)
        F->>N: notifyPromotion(memberId, email, hikeId, title)
    end
    opt Passage FULL vers OPEN
        F->>E: publish(HikeReopened)
    end
```

**Événements de domaine :** `RegistrationCancelled`, `RegistrationPromoted` (optionnel), `HikeReopened` (optionnel), `NotificationSent` (en cas de repêchage).

---

### 6.5 UC05 — Parcourir les randonnées (Manassé)

Consultation en lecture seule des randonnées ouvertes (`OPEN` et `FULL`), avec filtrage par nom de sentier, date, difficulté et compatibilité au niveau du randonneur connecté (`D ≤ L + 1`). Aucune fabrique, sauvegarde ni événement de changement d'état.

#### Niveau 1 — Interaction externe

*UC05 — Parcourir les randonnées, réalisation de niveau 1*

```mermaid
sequenceDiagram
    autonumber
    actor U as Visiteur ou Randonneur
    participant A as BrowseHikesImpl
    participant F as HikeFacade
    U->>A: browseHikes(query)
    A->>F: browseHikes(filter)
    F-->>A: List of HikeCatalogItem
    A-->>U: List of HikeSummaryDto
```

#### Niveau 2 — Réalisation interne

*UC05 — Parcourir les randonnées, réalisation de niveau 2*

```mermaid
sequenceDiagram
    autonumber
    participant F as HikeFacade
    participant R as HikeRepository
    participant T as TrailFacade
    participant M as MemberFacade
    opt Filtre par nom de sentier
        F->>T: findTrailIdsByName(trailName)
        T-->>F: trailIds
    end
    opt Randonneur connecté
        F->>M: getSkillLevel(memberId)
        M-->>F: skillLevel
    end
    F->>R: findOpenHikes()
    R-->>F: randonnées OPEN et FULL
    F->>F: filtrer (sentier, date, difficulté, D <= L + 1) et trier chronologiquement
    loop Pour chaque randonnée retenue
        F->>T: findTrail(hike.trailId)
        T-->>F: informations du sentier
        F->>M: findMember(hike.hikeLeaderId)
        M-->>F: informations organisateur
    end
    F-->>F: retourner List of HikeCatalogItem
```

**Événements de domaine :** Aucun (opération en lecture seule).

---

### 6.6 UC06 — Enregistrer un randonneur (Manassé)

Vérifie le code d'invitation, les informations obligatoires, la décharge de responsabilité et la présence d'un tuteur légal pour les mineurs, puis crée le membre `ACTIVE` et ouvre son compte utilisateur (`openAccount`).

#### Niveau 1 — Interaction externe

*UC06 — Enregistrer un randonneur, réalisation de niveau 1*

```mermaid
sequenceDiagram
    autonumber
    actor V as Visiteur
    participant A as RegisterHikerImpl
    participant M as MemberFacade
    V->>A: registerHiker(command)
    A->>M: registerHiker(command)
    M-->>A: memberId
    A-->>V: Confirmation d'enregistrement
```

#### Niveau 2 — Réalisation interne

*UC06 — Enregistrer un randonneur, réalisation de niveau 2*

```mermaid
sequenceDiagram
    autonumber
    participant F as MemberFacade
    participant I as IdentityFacade
    participant R as MemberRepository
    participant P as MemberRegistrationPolicy
    participant MF as MemberFactory
    participant M as Member
    participant E as DomainEventPublisher
    F->>I: validateInvitation(code, email)
    I-->>F: invitation valide
    F->>R: findByEmail(email)
    R-->>F: aucun membre existant
    F->>P: validate(birthDate, waiverAccepted, legalGuardianName, today)
    F->>MF: create(...)
    MF->>M: initialiser le membre (ACTIVE)
    MF-->>F: member
    F->>R: save(member)
    F->>I: openAccount(memberId, email, passwordHash, code)
    Note over F,R: En cas d'échec de openAccount, suppression compensatoire deleteById(member.id) (HM10)
    I-->>F: accountId
    F->>E: publish(MemberRegistered)
    F-->>F: retourner memberId
```

#### 6.6b Opération interne à UC06 : Ouvrir un compte (`openAccount`) (Manassé)

##### Niveau 1 — Interaction externe

*UC06b — Ouvrir un compte (`openAccount`), réalisation de niveau 1*

```mermaid
sequenceDiagram
    autonumber
    actor V as Visiteur
    participant A as Application
    participant I as IdentityFacade
    V->>A: openAccount(credentials, code)
    A->>I: openAccount(memberId, email, passwordHash, code)
    I-->>A: accountId
    A-->>V: Compte créé
```

##### Niveau 2 — Réalisation interne

*UC06b — Ouvrir un compte (`openAccount`), réalisation de niveau 2*

```mermaid
sequenceDiagram
    autonumber
    participant F as IdentityFacade
    participant IR as InvitationRepository
    participant AR as AccountRepository
    participant AF as AccountFactory
    participant A as Account
    participant I as InvitationCode
    participant E as DomainEventPublisher
    F->>IR: findByCode(code)
    IR-->>F: invitation
    F->>I: isValid(email)
    I-->>F: true
    F->>AR: findByEmail(email)
    AR-->>F: aucun compte existant
    F->>AF: create(memberId, email, passwordHash)
    AF->>A: initialiser avec rôle HIKER
    AF-->>F: account
    F->>AR: save(account)
    F->>I: markAsUsed()
    F->>IR: save(invitation)
    F->>E: publish(AccountOpened)
    F->>E: publish(InvitationCodeUsed)
    F-->>F: retourner accountId
```

**Événements de domaine :** `MemberRegistered`, `AccountOpened`, `InvitationCodeUsed`.

---

### 6.7 UC07 — Mettre à jour un randonneur (Manassé)

Couvre les trois opérations de l'interface `UpdateHiker` : mise à jour du profil personnel (avec conservation des inscriptions et avertissement si le niveau diminue), modification du statut d'adhésion par un administrateur et attribution d'une certification de chef de randonnée par un administrateur.

#### Niveau 1 — Interaction externe

*UC07 — Mettre à jour un randonneur, réalisation de niveau 1*

```mermaid
sequenceDiagram
    autonumber
    actor U as Randonneur ou Administrateur
    participant A as UpdateHikerImpl
    participant F as MemberFacade
    participant HF as HikeFacade
    U->>A: updateHikerProfile / updateMembershipStatus / registerLeaderCertification
    A->>F: updateProfile / updateMembershipStatus / assignLeaderCertification
    F-->>A: Boolean
    opt Niveau d'habileté abaissé
        A->>HF: warnMemberIfRegisteredAboveLevel(memberId, newLevel)
    end
    A-->>U: Confirmation
```

#### Niveau 2 — Réalisation interne

*UC07 — Mettre à jour un randonneur, réalisation de niveau 2*

```mermaid
sequenceDiagram
    autonumber
    participant F as MemberFacade
    participant I as IdentityFacade
    participant R as MemberRepository
    participant M as Member
    participant CF as CertificationFactory
    participant E as DomainEventPublisher
    F->>R: findById(memberId)
    R-->>F: member
    alt Modification personnelle autorisée
        F->>M: updateProfile(...)
        F->>R: save(member)
        F->>E: publish(MemberProfileUpdated)
        opt Niveau modifié
            F->>E: publish(SkillLevelChanged)
        end
    else Modification du statut par administrateur
        F->>I: isAdmin(updatedBy)
        I-->>F: true
        F->>M: updateMembershipStatus(status)
        F->>R: save(member)
        F->>E: publish(MembershipStatusChanged)
    else Attribution de certification par administrateur
        F->>I: isAdmin(approvedBy)
        I-->>F: true
        Note over F: vérifie expiresAt >= today et expiresAt > issuedAt
        F->>CF: create(number, issuedAt, expiresAt, maxLevel, approvedBy)
        CF-->>F: certification
        F->>M: assignCertification(certification)
        F->>R: save(member)
        F->>I: assignRole(memberId, HIKE_LEADER)
        F->>E: publish(LeaderCertificationAssigned)
    end
```

**Événements de domaine :** `MemberProfileUpdated`, `SkillLevelChanged` (optionnel), `MembershipStatusChanged`, `LeaderCertificationAssigned`, `NotificationSent` (en cas d'avertissement de niveau).

---

### 6.8 UC08 — Annuler une randonnée (Anwar)

Permet l'annulation globale avant le départ (même après fermeture) par l'organisateur assigné ou un administrateur, avec motif obligatoire. Les inscriptions actives (`CONFIRMED` et `WAITLISTED`) passent à `CANCELLED` ; les inscriptions déjà expirées ou annulées restent intactes (H06).

#### Niveau 1 — Interaction externe

*UC08 — Annuler une randonnée, réalisation de niveau 1*

```mermaid
sequenceDiagram
    autonumber
    actor A as Organisateur / Administrateur
    participant App as CancelHikeImpl
    participant F as HikeFacade
    A->>App: cancelHike(command)
    App->>F: cancelHike(hikeId, actorId, reason)
    F-->>App: Boolean / erreur métier
    App-->>A: résultat / compte rendu
```

#### Niveau 2 — Réalisation interne

*UC08 — Annuler une randonnée, réalisation de niveau 2*

```mermaid
sequenceDiagram
    autonumber
    participant F as HikeFacade
    participant I as IdentityFacade
    participant R as HikeRepository
    participant H as Hike
    participant E as DomainEventPublisher
    participant N as NotificationFacade
    F->>R: findById(hikeId)
    R-->>F: hike
    F->>I: isAdmin(actorId)
    I-->>F: isAdmin
    F->>H: cancel(actorId, isAdmin, reason, now)
    Note over H: vérifie autorisation, motif non vide, avant départ
    H->>H: status = CANCELLED, consigner auteur et motif
    loop Chaque inscription CONFIRMED ou WAITLISTED
        H->>H: cancel()
    end
    H-->>F: inscriptions annulées
    F->>R: save(hike)
    F->>E: publish(HikeCancelled)
    loop Chaque inscription annulée
        F->>E: publish(RegistrationCancelled)
        F->>N: notifyHikeCancellation(memberId, email, hikeId, title, reason)
    end
```

**Événements de domaine :** `HikeCancelled`, `RegistrationCancelled`, `NotificationSent`.

---

### 6.9 UC09 — Envoyer un rappel de randonnée (Anwar)

À J-1, vérifie d'abord la validité de la certification de l'organisateur. Si invalide, suspend la randonnée (`SUSPENDED_NO_LEADER`) et alerte l'administrateur (H07). Sinon, interroge le service météo (`WeatherPort`) et expédie le rappel aux participants confirmés avec ou sans avertissement météo.

#### Niveau 1 — Interaction externe

*UC09 — Envoyer un rappel de randonnée, réalisation de niveau 1*

```mermaid
sequenceDiagram
    autonumber
    actor A as Planificateur J-1
    participant App as SendHikeReminderImpl
    participant F as HikeFacade
    A->>App: sendHikeReminder(command)
    App->>F: sendHikeReminder(hikeId)
    F-->>App: ReminderDispatchSummary / erreur métier
    App-->>A: ReminderResultDto / compte rendu
```

#### Niveau 2 — Réalisation interne

*UC09 — Envoyer un rappel de randonnée, réalisation de niveau 2*

```mermaid
sequenceDiagram
    autonumber
    participant F as HikeFacade
    participant R as HikeRepository
    participant M as MemberFacade
    participant H as Hike
    participant N as NotificationFacade
    participant W as WeatherPort
    participant ES as EmailService
    participant E as DomainEventPublisher
    F->>R: findById(hikeId) / findDueForReminder(date)
    R-->>F: hike
    F->>M: getLeaderCertification(leaderId)
    M-->>F: certification
    alt Certification invalide à la date du départ
        F->>H: suspendNoLeader()
        F->>R: save(hike)
        F->>E: publish(HikeSuspendedNoLeader)
        F->>N: alertAdministrator(hikeId, title, leaderName, adminId, adminEmail)
    else Certification valide
        F->>H: getConfirmedParticipants()
        H-->>F: participants confirmés + MeetingPoint
        F->>N: sendReminder(hikeId, title, trailName, startDateTime, meetingPoint, participants)
        N->>W: forecast(meetingPoint, startDateTime)
        alt Pluie ou neige prévue
            W-->>N: WeatherForecast (hasWarning = true)
        else Météo normale ou service indisponible
            W-->>N: WeatherForecast normal ou exception interceptée
        end
        loop Chaque participant confirmé
            N->>ES: send(EmailMessage)
            N->>E: publish(NotificationSent)
        end
        N->>E: publish(ReminderSent)
        F->>H: markReminderSent(now)
        F->>R: save(hike)
    end
```

**Événements de domaine :** `HikeSuspendedNoLeader` (si certification invalide), `NotificationSent`, `ReminderSent`.

---

## 7. Déclaration d'utilisation de l'IA générative

Conformément aux consignes du cours SEG 3502 et aux recommandations de déclaration d'utilisation de l'IA en génie logiciel (`https://llm-guidelines.org/guidelines/declare-usage/`) :

- **Conception (sections 4, 5 et 6 — strictement sans IA) :** Aucun outil d'IA générative n'a été utilisé pour concevoir le modèle du domaine, les agrégats, les hypothèses, les décisions de conception ni les réalisations de cas d'utilisation. Anwar a conçu intégralement les sous-domaines `hike` et `trail`, les hypothèses H01–H09 et les diagrammes de séquence UC01, UC02, UC03, UC04, UC08 et UC09. Manassé a conçu intégralement les sous-domaines `member`, `identity` et `notification`, les hypothèses HM01–HM10, les événements correspondants, le diagramme d'intégration global et les diagrammes de séquence UC05, UC06 (avec ouverture de compte) et UC07.
- **Implémentation et intégration continue (sections 2 et 3 de l'énoncé — IA autorisée) :**
  - **Outil et modèle utilisés :** Google Antigravity (assistant de codage IA basé sur la famille de modèles Gemini ; le numéro de version exact du modèle n'est pas affiché par l'interface, utilisé le 7 décembre 2026).
  - **Parties concernées :**
    1. Implémentation Kotlin du modèle du domaine dans `src/main/kotlin/seg3102/carhms/domain/` (`hike`, `trail`, `member`, `identity`, `notification`, `common`) et des interfaces de services externes dans `src/main/kotlin/seg3102/carhms/application/services/`.
    2. Implémentation des neuf commandes d'application dans `src/main/kotlin/seg3102/carhms/application/usecases/implementation/`.
    3. Écriture des définitions d'étapes Cucumber (`src/test/kotlin/seg3102/carhms/contracts/steps/`), du lanceur `RunCucumberTest` et des stubs de fabriques, dépôts et services (`src/test/kotlin/seg3102/carhms/stubs/`).
    4. Configuration du workflow GitHub Actions manuel `.github/workflows/contrats.yml` (bonus TDD) et assemblage/mise en forme Markdown (blocs Mermaid) du présent document à partir des documents de conception rédigés par Anwar et Manassé.
  - **Ce qui a été demandé à l'outil :** Traduire fidèlement en Kotlin la conception rédigée par Anwar et Manassé sans en altérer les choix d'architecture, mettre à jour les contrats `.feature` pour refléter nos hypothèses et événements, implémenter les stubs et définitions d'étapes Cucumber, et exécuter le cycle TDD (implémentations vides en échec puis implémentations complètes en succès) sur GitHub Actions.
  - **Comment nous avons vérifié le résultat :**
    1. Relecture des classes, méthodes, invariants et événements Kotlin pour confirmer leur correspondance exacte avec nos diagrammes de classes et de séquence.
    2. Vérification en local et sur GitHub Actions de la phase rouge TDD (compilation réussie, échec de la totalité des 30 contrats Cucumber lorsque les cas d'utilisation sont vides).
    3. Vérification en local (`./gradlew test`) et sur GitHub Actions de la phase verte après implémentation (30 scénarios et 182 étapes réussis, 0 échec, 0 étape indéfinie ou ignorée).

---

## 8. Références

1. Commission de la capitale nationale (CCN), *Sentiers de la capitale nationale*, données ouvertes géospatiales, NCC ArcGIS Hub.
2. E. Evans, *Domain-Driven Design: Tackling Complexity in the Heart of Software*, Addison-Wesley, 2003.
3. V. Vernon, *Implementing Domain-Driven Design*, Addison-Wesley, 2013.
4. E. Gamma, R. Helm, R. Johnson, J. Vlissides, *Design Patterns: Elements of Reusable Object-Oriented Software*, Addison-Wesley, 1994 (patron Façade).
5. SEG 3502, *Livrable 2 : Domaine* et dépôt exemple `SEG3102-Fall2026/auction-system-tutorials` (branche `uc_realization`), Automne 2026.
6. Équipe CairnTech, *CAR-HMS — Livrable 1 : Analyse initiale du domaine & Contrats Cucumber*, octobre 2026.
7. Club Cairn, *CAR-Req-01 : Exigences initiales du système CAR-HMS*, Automne 2026.
8. Cucumber, *Gherkin Reference* et *Cucumber JVM*, https://cucumber.io/docs/.
9. Mermaid, *Class Diagrams* et *Sequence Diagrams*, https://mermaid.js.org/.
10. GitHub Docs, *Manually running a workflow (`workflow_dispatch`)*, https://docs.github.com/actions.
11. LLM Guidelines, *Declare usage*, https://llm-guidelines.org/guidelines/declare-usage/.

---

## Annexe A — Bonus : développement piloté par les tests avec intégration continue

Le workflow `.github/workflows/contrats.yml` compile le projet Kotlin et exécute l'ensemble des contrats Cucumber avec `./gradlew test --no-daemon`.
- **Déclenchement manuel uniquement :** `on: workflow_dispatch` (aucune exécution automatique sur `push`).
- **Délai d'expiration configuré :** `timeout-minutes: 15` au niveau du job et `timeout-minutes: 10` à l'étape `./gradlew test`.
- **Ordre TDD respecté :** fusion sur `main` du workflow, des définitions d'étapes, des stubs et des implémentations de cas d'utilisation vides en premier (première exécution en échec complet conservée), suivie de l'implémentation des cas d'utilisation et d'une exécution réussie de tous les tests.

| Exécution GitHub Actions | Commit testé | Résultat | Lien |
|---|---|---|---|
| Première exécution (TDD — implémentations vides) | `145098a8f4ba93ef293a2fbbc129e99861d8efd3` | Échec de tous les contrats (30/30 échecs) | https://github.com/Anwarito-lbd/SEG3502-CairnTech-CAR-HMS/actions/runs/47928281352 |
| Exécution après implémentation des cas d'utilisation | `3522fa0b6a064a669ee3be3eb27e8ce98f9c1203` | Réussite de tous les tests (30/30 scénarios, 182 étapes) | https://github.com/Anwarito-lbd/SEG3502-CairnTech-CAR-HMS/actions/runs/47928673966 |

L'exécution la plus récente (incluant les tests unitaires complémentaires `MemberIdentityNotificationTest` et les mises à jour documentaires) est consultable directement dans l'onglet [Actions](https://github.com/Anwarito-lbd/SEG3502-CairnTech-CAR-HMS/actions) du dépôt.
