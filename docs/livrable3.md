<div align="center">

# CAR-HMS — Système de gestion des événements de randonnée du Cairn

## Livrable 3 : Infrastructure et système complet

**Équipe CairnTech (Équipe 12)**

</div>

---

## 1. Page de couverture

| Élément | Information |
|---|---|
| **Équipe** | CairnTech (Équipe 12) |
| **Produit / Projet** | CAR-HMS (Cairn Hiking Management System) |
| **Numéro du livrable** | Livrable 3 : Infrastructure et système complet |
| **Date** | Décembre 2026 |
| **Cours** | SEG 3502 — Architecture et conception logicielle (Automne 2026, Université d'Ottawa) |
| **Professeurs** | Prof. Boqi Chen et Prof. Kalonji Kalala |
| **Dépôt GitHub** | https://github.com/Anwarito-lbd/SEG3502-CairnTech-CAR-HMS |

| Membre | Numéro d'étudiant | Nom d'utilisateur GitHub |
|---|---|---|
| Anwar | 300254189 | `Anwarito-lbd` |
| Manassé | 300268472 | `mxnsbiaya` |

---

## 2. Résumé

**Objectif.** Ce document décrit la réalisation complète de l'infrastructure du système CAR-HMS selon les principes de l'architecture propre (*Clean Architecture*), la justification des mécanismes satisfaisant les attributs de qualité, la conception de l'expérience utilisateur ainsi que la mise en œuvre de la fonctionnalité bonus de cartographie interactive des sentiers et points de rencontre.

**Public visé.** Les professeurs et correcteurs du cours SEG 3502, la dirigeante du Club de randonnée Cairn (Mme Ava Kami) ainsi que l'équipe bénévole de maintenance logicielle (M. Rio Valden et ses collègues).

**Résumé.** L'application finalise de bout en bout les douze cas d'utilisation du cahier des charges (`CAR-Req-01`) en couplant une interface monopage **Angular 20 / TypeScript** (dotée d'un adaptateur cartographique isolé Leaflet/OpenStreetMap) à un backend **Kotlin / Spring Boot** sécurisé par JWT et `BCrypt`, persisté sous **PostgreSQL 16**, intégré aux services externes (données CCN, météo Open-Meteo tolérante aux pannes, serveur courriel SMTP Mailpit) et déployé en une commande par **Docker Compose**.

---

## 3. Description de l'équipe et des rôles

| Membre | Rôle principal | Tâches effectuées pour le livrable 3 | Heures | Part |
|---|---|---|---|---|
| **Anwar** (`Anwarito-lbd`) | Architecte d'infrastructure, backend Spring Boot & Docker | Mise en place de la persistance JPA/PostgreSQL (`infrastructure.persistence`), du câblage d'inversion de dépendances (`DomainWiringConfig`), des adaptateurs externes (`OpenMeteoWeatherAdapter`, `SmtpEmailServiceAdapter`, `NccArcGisTrailAdapter`), du planificateur `@Scheduled` (UC02/UC09), de la conteneurisation Docker Compose et de l'extension du contrat `create_hike.feature` pour le bonus Carte. | ~25 h | 50 % |
| **Manassé** (`mxnsbiaya`) | Architecte sécurité, sous-domaine `reporting`, frontend Angular & AQ | Mise en œuvre de `domain.reporting` (UC12) et des cas d'utilisation d'authentification (UC10/UC11), sécurité Spring Security (`JwtTokenService` avec révocation, `BCryptPasswordHasher`, contrôle d'accès par rôles), application Angular 20 + adaptateur cartographique isolé (`MapProviderAdapter` / `LeafletMapAdapter`), maquettes/storyboards UX et tests d'intégration bout en bout. | ~25 h | 50 % |

**Répartition du travail.** Le travail a été réparti équitablement (50 % / 50 %) entre les deux membres de l'équipe, en continuité directe avec la répartition des sous-domaines établie aux livrables 1 et 2.

---

## 4. Hypothèses et modifications apportées au domaine et à la couche applicative

### 4.1 Hypothèses formulées pour le livrable 3

| ID | Hypothèse |
|---|---|
| **HL3-01** | **Fuseau horaire uniforme.** Toutes les règles temporelles (échéances d'inscription, planificateur de fermeture UC02 et rappels quotidiens J-1 UC09) s'exécutent sur une horloge `java.time.Clock` injectée dans le fuseau `America/Toronto` (région d'Ottawa-Gatineau). |
| **HL3-02** | **Authentification sans état avec révocation explicite.** Les sessions Web reposent sur des jetons JWT signés (`HMAC-SHA256`, durée de 12 h) ; la déconnexion (UC11) inscrit immédiatement le jeton dans un registre serveur de révocation afin d'invalider tout réemploi ultérieur du jeton. |
| **HL3-03** | **Réplication locale certifiée des sentiers CCN.** Conformément à l'énoncé (section 2 — *Services externes*), le système synchronise les sentiers publiés par la CCN via `NccArcGisTrailAdapter` et maintient une réplique locale certifiée (`ncc-trails-seed.json` persistée dans PostgreSQL) garantissant la continuité du service lorsque le serveur ArcGIS externe est lent ou indisponible. |
| **HL3-04** | **Serveur SMTP conteneurisé pour la vérification des courriels.** Afin de permettre aux correcteurs de vérifier visuellement tous les courriels expédiés sans clé SMTP tierce payante, Docker Compose déploie un serveur SMTP local **Mailpit** (port SMTP `1025`, interface Web `http://localhost:8025`). |
| **HL3-05** | **Jeu de données initial à dates relatives.** Au premier démarrage sur une base vide, `DemoDataSeeder` crée de façon idempotente des comptes de test (administrateur, organisateurs, randonneurs), trois codes d'invitation et sept randonnées dont les dates sont calculées relativement à la date courante (`J-1`, échéance échue, sorties futures), permettant de tester immédiatement UC02 et UC09 sans altérer les règles métier. |
| **HL3-06** | **Périmètre des statistiques du rapport de sentier (UC12).** Le nombre total de randonnées d'un rapport (`TrailUsageReport`) compte toutes les randonnées planifiées sur le sentier durant l'intervalle `[startDate, endDate]`, le nombre de randonnées annulées isole celles au statut `CANCELLED`, et le nombre de participants comptabilise les inscriptions `CONFIRMED` des sorties non annulées. |

### 4.2 Modifications apportées aux couches domaine et applicative depuis le livrable 2

Conformément aux consignes, chaque modification apportée aux paquetages `domain` et `application` est répertoriée et justifiée ci-dessous. Toutes les modifications sont rétrocompatibles : les ébauches (*stubs*) du livrable 2 sont demeurées intactes dans `src/test/kotlin/seg3102/carhms/stubs/` et la totalité des contrats Cucumber réussit avec `./gradlew test`.

| Élément modifié / ajouté | Couche | Description de la modification | Justification |
|---|---|---|---|
| Sous-domaine `domain.reporting` (`DateRange`, `TrailUsageReport`, `TrailUsageCalculator`, `ReportingFacade`, `ReportingFacadeImpl`) et cas d'utilisation `GenerateTrailUsageReport` | Domaine & Application | Ajout du calcul de statistiques par sentier et période, protégé par `identityFacade.isAdmin(requestedBy)`. | Le cas d'utilisation **UC12 (Générer un rapport d'utilisation des sentiers)** était exclu du livrable 2 mais est requis de bout en bout au livrable 3. |
| Ports `PasswordHasher` et `TokenService` (`application.services`) + cas d'utilisation `SignIn` et `SignOut` (`application.usecases`) | Application | Ajout des interfaces d'encodage de mot de passe et d'émission/révocation de jeton, orchestrées par `SignInImpl` (UC10) et `SignOutImpl` (UC11) ; ajout d'un champ `password` sur `RegisterHikerDto` encodé par `RegisterHikerImpl`. | Les cas d'utilisation **UC10 (Se connecter)** et **UC11 (Se déconnecter)** étaient exclus du livrable 2 mais sont obligatoires au livrable 3 sans introduire de dépendance Spring Security dans le domaine. |
| Port `NccTrailPort` (`application.services`) et cas d'utilisation `SyncNccTrails` | Application | Port d'acquisition des données de sentiers CCN (métadonnées et tracés GPS) et commande de synchronisation dans `TrailRepository`. | Permet d'alimenter le cache du domaine à partir des données ouvertes de la CCN tout en gardant l'adaptateur HTTP ArcGIS hors des couches internes. |
| Commandes de consultation et d'administration (`GetTrails`, `GetHikeDetails`, `GetMyHikes`, `GetMemberProfile`, `ManageInvitations`, `RunScheduledJobs`) + méthodes de lecture sur les façades | Domaine & Application | Exposition contrôlée des lectures et déclenchements planifiés à travers la couche `application.usecases`. | Respect strict de la règle d'architecture propre de l'énoncé : *« Les contrôleurs appellent ces commandes ; ils ne doivent jamais accéder directement aux dépôts ni aux fonctionnalités du domaine. »* |
| `Trail.routePoints`, `CreateHikeDto.meetingPointLatitude/Longitude`, `HikeFacade.createHike(..., meetingPoint)`, `HikeSummaryDto` et `create_hike.feature` | Domaine, Application & Contrats | Enregistrement d'un point de rencontre personnalisé choisi sur la carte et exposition du tracé GPS du sentier. | Exigence explicite de la **Fonctionnalité bonus : Carte de randonnée** (détaillée à la section 10). |

---

## 5. Justification architecturale

### 5.1 Conformité à l'architecture propre (*Clean Architecture*)

Le code source applique rigoureusement la règle d'inversion de dépendances (vérifiée automatiquement par un test d'architecture dédié dans `CarHmsIntegrationTest`) :
- **`domain`** ne dépend d'aucun cadriciel externe (aucun import `org.springframework`, `jakarta.persistence` ou HTTP) ; les fabriques et dépôts y demeurent de pures interfaces Kotlin.
- **`application`** dépend uniquement de `domain` ; elle définit les interfaces de commandes (`usecases`), leurs implémentations (`usecases.implementation`), les DTOs et les ports de services externes (`application.services`).
- **`infrastructure`** dépend de `application` et `domain` pour fournir les adaptateurs Web REST (`infrastructure.web`), la persistance relationnelle JPA (`infrastructure.persistence`), la sécurité (`infrastructure.security`), les clients externes (`infrastructure.external`), le planificateur (`infrastructure.scheduler`) et la configuration d'injection (`DomainWiringConfig`).
- Les contrôleurs Web (`AuthController`, `HikeController`, `TrailController`, `MemberAndAdminController`) n'invoquent **que** les interfaces du paquetage `application.usecases`.

*Figure 5.1 — Architecture propre et inversion des dépendances dans CAR-HMS*

```mermaid
flowchart TB
    subgraph INFRA["Couche Infrastructure (Spring Boot / Angular / Adaptateurs)"]
        UI["Frontend Angular 20 + MapProviderAdapter"]
        WEB["Adaptateurs Web REST (infrastructure.web)"]
        SCHED["Planificateur @Scheduled (HikeLifecycleScheduler)"]
        SEC["Sécurité JWT + BCrypt (infrastructure.security)"]
        JPA["Adaptateurs JPA PostgreSQL & Fabriques (infrastructure.persistence)"]
        EXT["Adaptateurs externes : OpenMeteo, Mailpit SMTP, CCN ArcGIS"]
    end

    subgraph APP["Couche Application (indépendante des frameworks)"]
        UC["Commandes & Cas d'utilisation UC01..UC12 (application.usecases)"]
        PORTS["Interfaces de services externes (application.services)"]
    end

    subgraph DOM["Couche Domaine (modèle tactique DDD pur)"]
        FAC["Façades : HikeFacade, TrailFacade, MemberFacade, IdentityFacade, NotificationFacade, ReportingFacade"]
        AGG["Agrégats, Entités, Objets-valeurs, Services & Événements de domaine"]
        REPOIF["Interfaces *Repository et *Factory"]
    end

    UI -->|API REST JSON| WEB
    WEB -->|appelle uniquement| UC
    SCHED -->|appelle| UC
    SEC -.->|implémente TokenService & PasswordHasher| PORTS
    EXT -.->|implémente WeatherPort, EmailService, NccTrailPort| PORTS
    JPA -.->|implémente *Repository & *Factory| REPOIF
    UC --> FAC
    UC --> PORTS
    FAC --> AGG
    FAC --> REPOIF
```

### 5.2 Satisfaction des attributs de qualité (`CAR-Req-01`, section 2.2)

| Attribut de qualité du cahier des charges | Mécanisme architectural mis en œuvre | Composants clés & vérification |
|---|---|---|
| **1. Authentification et autorisation systématiques** *(« Tout accès aux fonctionnalités autre que la consultation des randonnées ouvertes doit exiger une authentification et une autorisation. »)* | Chaîne de filtres Spring Security sans état (`SessionCreationPolicy.STATELESS`) combinée à `JwtAuthenticationFilter`. Seuls `GET /api/hikes`, `GET /api/hikes/{id}`, `GET /api/trails`, `POST /api/auth/signin`, `POST /api/members/register` et `GET /api/health` sont publics. Toutes les autres routes exigent un jeton JWT valide non révoqué et vérifient les rôles (`ROLE_HIKER`, `ROLE_HIKE_LEADER`, `ROLE_ADMIN`). Une seconde ligne de défense métier valide les droits dans les façades (`IdentityFacade.isAdmin`, `Hike.cancel` réservé au chef assigné ou à un administrateur). | `SecurityConfig`, `JwtAuthenticationFilter`, `JwtTokenService` (avec ensemble concurrent de jetons révoqués dès `POST /api/auth/signout`). Vérifié par `CarHmsIntegrationTest` et `SecurityAndReportingTest` (`401 Unauthorized` anonyme ou jeton altéré/expiré, `403 Forbidden` rôle insuffisant, `401` immédiat après déconnexion). |
| **2. Confidentialité et sécurité des informations des randonneurs** *(« Toutes les informations sur les randonneurs doivent être stockées de façon sécuritaire afin d'en assurer la confidentialité. »)* | 1) **Mots de passe** : jamais stockés en clair ; hachés systématiquement avec `BCrypt` salé (facteur de coût 10) via `BCryptPasswordHasher`.<br>2) **Cloisonnement des DTOs** : les endpoints publics retournent uniquement `HikeSummaryDto` (nom complet de l'organisateur et places disponibles, sans courriel, téléphone, adresse domiciliaire, date de naissance, tuteur légal ni contact d'urgence). Les renseignements personnels (`MemberProfileDto`) ne sont accessibles qu'au membre authentifié lui-même (`GET /api/members/me`) ou à un administrateur (`GET /api/members`, `ROLE_ADMIN`).<br>3) **Persistance isolée** : PostgreSQL 16 protégé par authentification dédiée dans le réseau interne Docker Compose. | `BCryptPasswordHasher`, `HikeSummaryDto` vs `MemberProfileDto`, `GetMemberProfileImpl`. Vérifié par assertion d'absence de champs privés (`phone`, `homeAddress`) dans les réponses publiques. |
| **3. Tolérance à l'indisponibilité des services externes** *(« L'indisponibilité du ou des services externes ne doit pas empêcher le système de fonctionner correctement. »)* | Patron **Ports et Adaptateurs** avec dégradation gracieuse (*graceful degradation*) et délais d'expiration courts (`4 s`) sur chaque appel réseau externe :<br>• **Météo (`WeatherPort`)** : `OpenMeteoWeatherAdapter` applique un `connectTimeout` et `timeout` de `4000 ms` et convertit toute erreur réseau/DNS/HTTP en `WeatherServiceUnavailableException`. `NotificationFacadeImpl.sendReminder` intercepte cette exception et compose le courriel de rappel J-1 **sans bloc d'avertissement météo**, garantissant l'envoi systématique du rappel.<br>• **Sentiers CCN (`NccTrailPort`)** : les randonnées consultent exclusivement le cache relationnel local (`TrailRepository`). Si l'API ArcGIS de la CCN échoue lors d'une synchronisation, `NccArcGisTrailAdapter` bascule automatiquement sur la réplique certifiée `ncc-trails-seed.json`.<br>• **Courriel (`EmailService`)** : `NotificationFacadeImpl.dispatchSingle` encadre l'appel SMTP d'un bloc `try/catch`, consigne un statut `FAILED` (`NotificationFailed`) en cas d'indisponibilité SMTP et poursuit le traitement métier sans annuler l'opération du randonneur ni bloquer les autres destinataires. | `OpenMeteoWeatherAdapter`, `NccArcGisTrailAdapter`, `SmtpEmailServiceAdapter`, `NotificationFacadeImpl`. Vérifié à la fois dans les contrats Cucumber (`send_hike_reminder.feature`) et dans `CarHmsIntegrationTest` avec URL météo injoignable (`http://127.0.0.1:1`). |
| **4. Maintenabilité et évolutivité technique** *(contraintes de l'équipe bénévole de M. Rio Valden, `CAR-Req-01`, section 2.3)* | Pile normalisée **Angular 20 / TypeScript** + **Kotlin / Spring Boot 3.4**, séparation stricte entre entités du domaine et entités JPA (`*JpaEntity`), et isolation du fournisseur de tuiles cartographiques derrière le jeton d'injection `MAP_PROVIDER_ADAPTER`. | `DomainWiringConfig`, `JpaRepositoryAdapters`, `MapProviderAdapter` / `LeafletMapAdapter`, suite automatisée de 64 tests (`./gradlew test`). |

#### Matrice de contrôle d'accès par rôles (RBAC) et défense en profondeur

En complément de la chaîne de filtres `SecurityConfig` (où `GET /api/hikes/manage` est explicitement déclaré avant le motif générique `GET /api/hikes/{id}` afin d'éviter toute ambiguïté de correspondance), les façades du domaine réappliquent les règles d'autorisation métier (`IdentityFacade.isAdmin`, `ReportingFacadeImpl`, `SignInImpl`, `Hike.cancel`) :

| Catégorie de routes REST | Visiteur anonyme | `ROLE_HIKER` | `ROLE_HIKE_LEADER` | `ROLE_ADMIN` | Défense en profondeur (Domaine / Application) |
|---|---|---|---|---|---|
| `GET /api/health`, `GET /api/hikes`, `GET /api/hikes/{id}`, `GET /api/trails`, `POST /api/auth/signin`, `POST /api/members/register` | Autorisé (`200`/`201`) | Autorisé | Autorisé | Autorisé | `HikeSummaryDto` exclut les données personnelles privées ; `SignInImpl` vérifie `BCrypt` + compte actif ; `MemberFacadeImpl` exige un code d'invitation valide. |
| `GET /api/auth/me`, `POST /api/auth/signout`, `GET/PUT /api/members/me`, `GET /api/members/me/registrations`, `POST/DELETE /api/hikes/{id}/signup` | Refusé (`401`) | Autorisé | Autorisé | Autorisé | Identité extraite exclusivement du principal JWT (`AuthenticatedUser.memberId`) ; `SignOutImpl` révoque immédiatement le jeton dans `JwtTokenService`. |
| `GET /api/hikes/manage`, `POST /api/hikes`, `POST /api/hikes/{id}/cancel` | Refusé (`401`) | Refusé (`403`) | Autorisé | Autorisé | `HikeEligibilityService` valide la certification active et le niveau maximal ; `Hike.cancel` limite l'annulation au chef assigné ou à un administrateur. |
| `GET /api/members`, `PUT /api/members/{id}/status`, `POST /api/members/{id}/certification`, `/api/invitations/**`, `/api/reports/**`, `/api/admin/**`, `POST /api/hikes/{id}/close`, `POST /api/hikes/{id}/reminder` | Refusé (`401`) | Refusé (`403`) | Refusé (`403`) | Autorisé | `MemberFacadeImpl`, `ReportingFacadeImpl` et `ManageInvitationsImpl` revérifient `IdentityFacade.isAdmin(actorId)` (compte actif + rôle `ADMIN`). |

### 5.3 Concurrence et déploiement

**Style d'architecture choisi pour la concurrence.** Nous avons retenu une architecture **Client riche Web monopage (SPA Angular) + API REST sans état (*Stateless REST Backend* Spring Boot sur pool de threads Tomcat) + SGBD transactionnel PostgreSQL 16** :
1. **Concurrence des requêtes HTTP sans état** : chaque requête porte son jeton JWT dans l'en-tête `Authorization: Bearer`. Le backend ne maintient aucune session utilisateur en mémoire (hormis la table thread-safe `ConcurrentHashMap.newKeySet()` des jetons révoqués), ce qui permet au pool de threads du serveur Web de traiter les consultations et inscriptions concurrentes sans contention de session et autorise une réplication horizontale directe du conteneur `backend`.
2. **Cohérence transactionnelle et ordre FIFO** : la persistance PostgreSQL garantit l'atomicité ACID des écritures sur l'agrégat `Hike` et ses `Registration` (cascade JPA). L'ordre d'arrivée en liste d'attente est déterminé par le compteur monotone `registrationOrder` persisté par inscription.
3. **Exécution asynchrone planifiée** : un thread de planification Spring (`@EnableScheduling` / `HikeLifecycleScheduler`) exécute périodiquement la clôture des randonnées échues (UC02, toutes les 15 minutes) et l'envoi des rappels J-1 (UC09, tous les jours à 08 h 00 `America/Toronto`) en passant par le même cas d'utilisation `RunScheduledJobs` que le déclencheur manuel d'administration.

**Architecture de déploiement Docker Compose.** Le fichier `docker-compose.yml` orchestre quatre conteneurs reliés par un réseau virtuel privé Docker :

*Figure 5.2 — Diagramme de déploiement des conteneurs Docker Compose et communications externes*

```mermaid
flowchart LR
    BROWSER["Navigateur Web Client<br/>(Visiteur, Randonneur, Organisateur, Admin)"]

    subgraph DOCKER["Environnement Docker Compose (réseau interne car-hms)"]
        FE["Conteneur carhms-frontend<br/>Nginx 1.27 + Bundle Angular 20<br/>Port exposé : 4200 → 80"]
        BE["Conteneur carhms-backend<br/>Eclipse Temurin JRE 21<br/>Kotlin / Spring Boot 3.4<br/>Port exposé : 8080"]
        PG[("Conteneur carhms-postgres<br/>PostgreSQL 16 Alpine<br/>Port : 5432 + volume carhms_pgdata")]
        MP["Conteneur carhms-mailpit<br/>Serveur SMTP & Webmail de test<br/>Ports : 1025 (SMTP) / 8025 (UI Web)"]
    end

    subgraph EXT["Services externes sur Internet"]
        OSM["Serveur de tuiles OpenStreetMap<br/>(tile.openstreetmap.org)"]
        METEO["API météo Open-Meteo<br/>(api.open-meteo.com)"]
        NCC["Données ouvertes CCN ArcGIS<br/>(services2.arcgis.com)"]
    end

    BROWSER -->|"HTTP :4200 (SPA HTML/JS/CSS)"| FE
    BROWSER -->|"HTTPS Tuiles cartographiques"| OSM
    BROWSER -->|"HTTP :8025 (Consultation courriels)"| MP
    FE -->|"Proxy inverse HTTP /api/* → backend:8080"| BE
    BE -->|"JDBC / TCP :5432 (JPA / Hibernate)"| PG
    BE -->|"SMTP :1025 (JavaMailSender)"| MP
    BE -.->|"HTTPS REST JSON (timeout 4s, non bloquant)"| METEO
    BE -.->|"HTTPS GeoJSON (fallback cache local CCN)"| NCC
```

---

## 6. Conception de l'expérience utilisateur

### 6.1 Maquette filaire (*Wireframe*) de l'interface utilisateur

L'interface adopte une disposition claire en trois zones :
1. **Barre de navigation contextuelle supérieure** : affiche l'identité du Club Cairn, les liens adaptés dynamiquement au rôle courant (`Randonnées`, `Sentiers CCN`, `Mon profil & inscriptions`, `Organiser`, `Administration`) et la pastille de session (ou les boutons `S'enregistrer` / `Connexion` en mode visiteur).
2. **Bandeau de filtrage multi-critères** : recherche instantanée par nom de sentier, date, difficulté et filtre de compatibilité au niveau du randonneur connecté (`D ≤ L + 1`).
3. **Grille principale à deux colonnes** : cartes synthétiques des randonnées à gauche et panneau latéral fixe à droite regroupant la **carte interactive** (tracé du sentier CCN + marqueur du point de rencontre), les compteurs d'inscriptions et les boutons d'action contextuels (`S'inscrire`, `Liste d'attente`, `Annuler mon inscription`).

*Figure 6.1 — Maquette filaire principale de l'application Web Angular CAR-HMS*

![Maquette filaire de l'interface utilisateur CAR-HMS](images/wireframe-ui.svg)

### 6.2 Storyboards des cas d'utilisation principaux

#### Storyboard 1 — Connexion (UC10)

*Figure 6.2 — Storyboard du flux de connexion d'un utilisateur enregistré (UC10)*

![Storyboard Connexion UC10](images/storyboard-login.svg)

```mermaid
flowchart LR
    V1["Vue /hikes (Visiteur anonyme)"] -->|"Clic « Connexion (UC10) »"| V2["Vue /login (Saisie courriel + mot de passe)"]
    V2 -->|"POST /api/auth/signin (BCrypt + JWT)"| D{"Authentification valide ?"}
    D -->|"Non (400)"| E["Bandeau d'erreur sur /login"]
    D -->|"Oui (200 AuthSessionDto)"| V3["Redirection /hikes avec menus du rôle déverrouillés"]
```

#### Storyboard 2 — Déconnexion (UC11)

*Figure 6.3 — Storyboard du flux de déconnexion et révocation du jeton (UC11)*

![Storyboard Déconnexion UC11](images/storyboard-logout.svg)

```mermaid
flowchart LR
    S1["Toute vue authentifiée (/profile, /organizer, /admin, /hikes)"] -->|"Clic « Déconnexion (UC11) » dans l'en-tête"| S2["POST /api/auth/signout (révocation serveur du JWT) + suppression localStorage"]
    S2 --> S3["Redirection vers /login en mode Visiteur (routes protégées verrouillées)"]
```

#### Storyboard 3 — Créer une randonnée avec sélection sur carte (UC01 + Bonus)

*Figure 6.4 — Storyboard du flux de création d'une randonnée par un organisateur certifié (UC01)*

![Storyboard Créer une randonnée UC01](images/storyboard-create-hike.svg)

```mermaid
flowchart LR
    C1["Vue /organizer : sélection d'un sentier CCN"] -->|"Tracé GPS du sentier affiché sur la carte"| C2["Clic sur la carte pour fixer le point de rencontre + saisie horaire/capacité"]
    C2 -->|"POST /api/hikes"| C3{"Invariants métier valides ?<br/>(certif., niveau, saison, limite ≤ 14j)"}
    C3 -->|"Violation"| C4["Message d'erreur métier explicite"]
    C3 -->|"Succès (201)"| C5["Randonnée créée à l'état OPEN et visible sur /hikes avec sa carte"]
```

#### Storyboard 4 — S'inscrire à une randonnée (UC03)

*Figure 6.5 — Storyboard du flux d'inscription d'un randonneur à une sortie (UC03)*

![Storyboard S'inscrire à une randonnée UC03](images/storyboard-signup-hike.svg)

```mermaid
flowchart LR
    R1["Vue /hikes : sélection d'une randonnée compatible (D ≤ L + 1)"] --> R2["Panneau détail : visualisation du tracé CCN et du point de rencontre"]
    R2 -->|"Clic « Confirmer mon inscription » (POST /api/hikes/{id}/signup)"| R3{"Places disponibles ?"}
    R3 -->|"Oui"| R4["Statut CONFIRMED (passage à FULL si dernière place) + courriel de confirmation"]
    R3 -->|"Non (randonnée FULL)"| R5["Statut WAITLISTED (rang FIFO affiché) + courriel de liste d'attente"]
```

### 6.3 Cartographie des vues Angular, gardes de navigation et principes d'utilisabilité

L'interface Angular 20 aligne la navigation côté client sur la matrice de sécurité serveur afin d'éviter les actions mortes et d'offrir un retour immédiat à l'utilisateur :

| Route Angular | Garde de navigation (`app.routes.ts`) | Rôles visés | Cas d'utilisation couverts | Mécanismes UX & rétroaction |
|---|---|---|---|---|
| `/hikes` | Publique (page par défaut) | Tous (Visiteur à Admin) | UC03, UC04, UC05 + Bonus Carte | Filtres multi-critères (sentier, date, difficulté, `D ≤ L + 1`), carte interactive Leaflet (tracé CCN + point de rencontre), affichage du rang FIFO et boutons contextuels selon la session. |
| `/trails` | Publique | Tous | Catalogue CCN + Bonus Carte | Liste synchronisée des sentiers avec secteur, surface, stationnement et polyligne GPS complète sur la carte. |
| `/register` | Publique | Visiteur muni d'une invitation | UC06 | Formulaire guidé (code d'invitation, décharge obligatoire, champ tuteur légal pour mineurs < 18 ans) avec lien direct vers `/login` après création. |
| `/login` | Publique | Visiteur | UC10 | Formulaire courriel/mot de passe, bandeau d'erreur explicite sur échec (`400`) et raccourcis 1 clic pour les comptes de démonstration. |
| `/profile` | `authGuard` (redirige vers `/login`) | `HIKER`, `HIKE_LEADER`, `ADMIN` | UC04, UC07 | Édition des coordonnées et du niveau d'habileté (conservation des réservations existantes), affichage de la certification courante et annulation directe des inscriptions actives. |
| `/organizer` | `organizerGuard` (redirige vers `/hikes`) | `HIKE_LEADER`, `ADMIN` | UC01, UC08 + Bonus Carte | Sélection d'un sentier CCN, clic interactif sur la carte pour fixer `meetingPointLatitude`/`Longitude`, création de sortie et annulation avec motif obligatoire. |
| `/admin` | `adminGuard` (redirige vers `/hikes`) | `ADMIN` | UC02, UC07, UC09, UC12 | Quatre onglets dédiés (planificateurs UC02/UC09 + statut météo, rapports UC12, gestion des membres/certifications, codes d'invitation & sync CCN) et lien direct vers la boîte Mailpit (`:8025`). |

**Principes d'ergonomie et de résilience UX retenus :**
- **Synchronisation automatique de session (`authInterceptor`)** : chaque requête sortante reçoit l'en-tête `Authorization: Bearer <jwt>` ; en cas de réponse `401 Unauthorized` (jeton révoqué ou expiré), l'intercepteur purge automatiquement la session locale pour éviter tout état incohérent dans l'interface.
- **Erreurs métier lisibles** : `GlobalExceptionHandler` renvoie des messages structurés (`{"error": "..."}`) en français (`400` violation d'invariant, `401` authentification requise, `403` rôle insuffisant, `404` ressource introuvable) affichés directement dans des bandeaux d'alerte contextuels sans rechargement de page.
- **Navigation adaptée au rôle** : la barre supérieure (`AppComponent`) n'affiche que les onglets correspondant aux rôles du compte connecté et présente en permanence la pastille d'identité (nom complet, niveau d'habileté et bouton *Déconnexion UC11*).

---

## 7. Déclaration relative à l'IA générative

Conformément à la section 1.7 de l'énoncé du livrable 3 et aux lignes directrices de transparence en génie logiciel (https://llm-guidelines.org/guidelines/declare-usage/) :

- **Travail réalisé et piloté par l'équipe (conception, décisions d'architecture et assurance qualité) :**
  - Le modèle du domaine (agrégats, invariants, façades, événements) et les réalisations de cas d'utilisation proviennent de la conception sans IA réalisée par Anwar et Manassé au livrable 2.
  - Les décisions architecturales du livrable 3 (choix de la pile Spring Boot / PostgreSQL / Angular 20, stratégie d'authentification JWT sans état avec révocation, matrice RBAC, tolérance aux pannes météo/CCN/SMTP, isolation du fournisseur cartographique derrière `MapProviderAdapter`, hypothèses HL3-01 à HL3-06, définition des parcours utilisateurs et scénario de démonstration) ainsi que la revue critique du code, la correction de défauts (notamment l'ordre des règles de sécurité sur `GET /api/hikes/manage` dans `SecurityConfig.kt`) et la validation complète du système ont été effectuées par l'équipe.
- **Outil d'IA utilisé en assistance à l'implémentation :** **Google Antigravity** (assistant de codage basé sur la famille de modèles Gemini ; version exacte non affichée par l'interface, utilisé le 7 décembre 2026).
- **Parties concernées par l'assistance IA :**
  1. **Squelettes et adaptateurs d'infrastructure backend** (`src/main/kotlin/seg3102/carhms/infrastructure/`) : génération assistée des entités/adaptateurs JPA, des contrôleurs REST, du câblage Spring (`DomainWiringConfig.kt`), des composants JWT/BCrypt et des adaptateurs externes (`OpenMeteoWeatherAdapter`, `SmtpEmailServiceAdapter`, `NccArcGisTrailAdapter`) à partir de nos interfaces de ports et façades.
  2. **Implémentation ciblée de UC10, UC11 et UC12** : traduction en Kotlin des cas d'utilisation d'authentification (`SignInImpl`, `SignOutImpl`), du sous-domaine `reporting` (`ReportingFacadeImpl`, `TrailUsageCalculator`) et de l'extension du contrat `create_hike.feature`.
  3. **Code frontend Angular, conteneurisation et tests automatisés** : génération assistée des composants Angular (`frontend/`), de `LeafletMapAdapter`, des fichiers Docker (`Dockerfile`, `docker-compose.yml`), de la mise en forme SVG des maquettes/storyboards et des suites de tests (`CarHmsIntegrationTest`, `SecurityAndReportingTest`).
- **Tâches demandées à l'outil :** Accélérer l'écriture du code technique répétitif (*boilerplate* JPA, contrôleurs REST, formulaires Angular, fichiers Docker et cas de test) en respectant strictement l'architecture propre, les interfaces et les règles métier définies par l'équipe.
- **Vérification et appropriation par l'équipe :**
  1. **Revue et corrections manuelles** : relecture des règles d'accès, des invariants et des flux de bout en bout, ayant notamment conduit à corriger la priorité de la règle Spring Security sur `GET /api/hikes/manage` et à renforcer la couverture de tests RBAC/UC10–UC12.
  2. **Exécution complète de `./gradlew test`** : réussite des **64 tests automatisés** (31 scénarios Cucumber, 15 tests unitaires de domaine `MemberIdentityNotificationTest`, 4 tests d'intégration `CarHmsIntegrationTest` et 14 tests unitaires/RBAC `SecurityAndReportingTest`).
  3. **Audit automatisé d'architecture propre** : test vérifiant l'absence totale d'imports Spring/JPA dans `domain` et `application`, ainsi que l'absence d'accès direct des contrôleurs Web aux dépôts ou façades.
  4. **Validation du frontend et des scénarios de panne** : compilation stricte Angular (`npm run build`, `strictTemplates: true`), vérification manuelle des parcours utilisateurs (UC01 à UC12) et validation de la tolérance aux pannes météo.

---

## 8. Démonstration

- **Lien vers la vidéo de démonstration (~10 minutes) :**  
  *[Lien vidéo de démonstration de l'équipe CairnTech — à insérer lors du téléversement final sur YouTube / OneDrive uOttawa / Google Drive]*

**Plan vérifié couvert par la démonstration :**
1. **Démarrage & consultation anonyme (UC05 + Bonus Carte)** : lancement de `docker compose up`, visite de `http://localhost:4200` sans connexion, consultation des sentiers CCN et de leurs tracés GPS, filtrage des randonnées ouvertes et visualisation du point de rencontre sur la carte, vérification du refus d'accès aux pages protégées.
2. **Enregistrement d'un randonneur (UC06) & Connexion / Déconnexion (UC10 / UC11)** : création d'un compte avec le code d'invitation `CAIRN-2026-NEW1` (et validation de l'exigence de tuteur légal pour un mineur), connexion, puis déconnexion avec révocation du jeton.
3. **Création d'une randonnée avec sélection du point de rencontre sur la carte (UC01 + Bonus Carte)** : connexion en tant qu'organisateur (`organisateur@cairn.ca`), sélection d'un sentier CCN, clic sur la carte interactive pour placer le point de rassemblement et publication de la randonnée `OPEN`, puis consultation de la nouvelle sortie sur la carte par un randonneur.
4. **Inscription, passage à `FULL`, liste d'attente FIFO et annulation avec repêchage (UC03 / UC04)** : inscription confirmée jusqu'à saturation de la capacité, placement automatique du randonneur suivant en liste d'attente, annulation d'un inscrit confirmé provoquant la promotion automatique du premier en attente et vérification des courriels reçus dans **Mailpit (`http://localhost:8025`)**.
5. **Mise à jour du profil, administration et annulation de randonnée (UC07 / UC08)** : modification du profil par un randonneur, modification d'un statut d'adhésion et attribution d'une certification de chef par l'administrateur (`admin@cairn.ca`), puis annulation globale d'une randonnée avec motif et courriels d'avis.
6. **Fermeture à l'échéance (UC02), rappel J-1 (UC09), résilience en cas de panne météo et rapport d'utilisation (UC12)** : déclenchement manuel de UC02 (expiration de la liste d'attente) et de UC09 depuis l'onglet Administration ; démonstration avec Open-Meteo actif puis avec `WEATHER_API_URL=http://meteo-injoignable.invalid` prouvant que le rappel J-1 est tout de même envoyé sans avertissement météo ; génération du rapport statistique d'utilisation des sentiers (UC12).

---

## 9. Références

1. Club de randonnée Cairn, *CAR-Req-01 : Document des exigences initiales du système CAR-HMS*, SEG 3102 / SEG 3502, Université d'Ottawa, Automne 2026.
2. Équipe CairnTech, *Livrable 1 : Analyse initiale du domaine et contrats Cucumber* et *Livrable 2 : Modélisation et implémentation du domaine*, Automne 2026.
3. R. C. Martin, *Clean Architecture: A Craftsman's Guide to Software Structure and Design*, Prentice Hall, 2017.
4. E. Evans, *Domain-Driven Design: Tackling Complexity in the Heart of Software*, Addison-Wesley, 2003.
5. Commission de la capitale nationale (CCN), *Sentiers de la capitale nationale — Données ouvertes géospatiales*, NCC ArcGIS Hub (https://ncc-hub-ncc-ccn.hub.arcgis.com/datasets/c0b7abc0c9a74a0285807ea257ae4e00_1/about).
6. Spring Framework Documentation, *Spring Boot 3.4, Spring Data JPA & Spring Security Reference*, https://docs.spring.io/.
7. Angular Team, *Angular 20 Documentation*, https://angular.dev/.
8. Leaflet & OpenStreetMap, *Leaflet JavaScript Library for Interactive Maps*, https://leafletjs.com/ et https://www.openstreetmap.org/.
9. Open-Meteo, *Free Weather Forecast API Documentation*, https://open-meteo.com/en/docs.
10. Mailpit, *Email and SMTP testing tool for developers*, https://mailpit.axllent.org/.
11. LLM Guidelines, *Guidelines for Declaring Generative AI Usage in Software Engineering*, https://llm-guidelines.org/guidelines/declare-usage/.

---

## 10. Fonctionnalité bonus : Carte de randonnée

Afin de répondre au besoin des nouveaux membres du Club Cairn souhaitant localiser visuellement les parcours du parc de la Gatineau et de la Ceinture de verdure ainsi que le lieu exact de rassemblement, nous avons mis en œuvre l'intégralité de la fonctionnalité de carte interactive :

1. **Affichage de l'itinéraire des sentiers CCN** : dans la vue *Sentiers CCN* (`/trails`), la sélection d'un sentier affiche son tracé géographique complet (polyligne multi-points issue des coordonnées CCN) ainsi que son point de départ officiel.
2. **Sélection interactive du point de rencontre à la création (UC01)** : dans la vue *Organiser* (`/organizer`), le choix d'un sentier centre la carte sur son itinéraire ; un clic de l'organisateur sur la carte positionne dynamiquement le marqueur de rassemblement et alimente les coordonnées `meetingPointLatitude` et `meetingPointLongitude` transmises à la commande `CreateHike`.
3. **Consultation combinée de l'itinéraire et du point de rencontre (UC05)** : dans la vue *Randonnées ouvertes* (`/hikes`), chaque randonnée sélectionnée affiche simultanément la polyligne verte du sentier CCN et le marqueur ambre du point de rencontre choisi par l'organisateur.

### Modifications de conception apportées et justifications

| Composant modifié / créé | Couche | Modification | Justification architecturale |
|---|---|---|---|
| `Trail.routePoints: List<GeoCoordinates>` (et `TrailFactory`) | Domaine (`domain.trail`) | Ajout de la séquence ordonnée des coordonnées géographiques formant le tracé du sentier (valeur par défaut vide préservant tous les tests existants). | Le tracé est une propriété intrinsèque d'un sentier publié par la CCN (`CAR-Req-01`, Glossaire *Sentier*), représentée par l'objet-valeur pur `GeoCoordinates` déjà présent au livrable 2 sans aucun couplage à une bibliothèque cartographique. |
| `Hike.meetingPoint: MeetingPoint` et `HikeFacade.createHike(..., meetingPoint: MeetingPoint?)` | Domaine (`domain.hike`) | Paramètre optionnel `meetingPoint` sur `HikeFacade.createHike` : utilise le point choisi par l'organisateur s'il est fourni, ou à défaut les coordonnées de départ du sentier CCN. | Valorise directement l'objet-valeur `MeetingPoint(latitude, longitude)` conçu dès le livrable 2 tout en validant les bornes géographiques (`[-90..90]`, `[-180..180]`) dans le domaine. |
| `CreateHikeDto`, `HikeSummaryDto`, `GeoPointDto`, `CreateHikeImpl`, `BrowseHikesImpl` | Application (`application`) | Ajout de `meetingPointLatitude` et `meetingPointLongitude` en entrée de `CreateHikeDto`, et de `trailRoute: List<GeoPointDto>` + coordonnées du point de rencontre en sortie de `HikeSummaryDto`. | Transporte les coordonnées géographiques neutres entre l'interface utilisateur et le domaine sans exposer d'objets spécifiques à un fournisseur de cartes. |
| `create_hike.feature` & `CreateHikeSteps.kt` | Contrats Cucumber (`src/test`) | Ajout du scénario *« Création d'une randonnée avec point de rencontre choisi sur la carte (Bonus) »* vérifiant la persistance exacte des coordonnées choisies. | Répond à l'exigence explicite de l'énoncé : *« le contrat `createHike` est mis à jour en conséquence »*. |
| `MapProviderAdapter` (`MAP_PROVIDER_ADAPTER`), `LeafletMapAdapter` et `HikeMapComponent` | Infrastructure Frontend (`frontend/src/app/infrastructure/map`) | Définition d'un port abstrait TypeScript `MapProviderAdapter` (`createMap`, `setTrailRoute`, `setMeetingPoint`, `enablePointSelection`) injecté par jeton Angular et implémenté par `LeafletMapAdapter` (Leaflet 1.9 + tuiles OpenStreetMap). | Respecte strictement l'exigence d'isolation : *« Le service de cartographie est accessible via un adaptateur situé en dehors des couches domaine et application, de sorte que le remplacement du fournisseur de cartes ne modifie que cet adaptateur. »* Remplacer OpenStreetMap/Leaflet par Mapbox ou Google Maps ne requiert qu'une nouvelle classe implémentant `MapProviderAdapter` dans `app.config.ts`. |

*Figure 10.1 — Isolation du fournisseur de cartes par le patron Adaptateur hors des couches domaine et application*

```mermaid
classDiagram
    class BrowseHikesPageComponent {
        +selectedHike : HikeDetailDto
    }
    class OrganizerPageComponent {
        +onMapPointPicked(point : GeoPointDto)
    }
    class HikeMapComponent {
        +routePoints : GeoPointDto[]
        +meetingPoint : GeoPointDto
        +selectable : boolean
    }
    class MapProviderAdapter {
        <<Interface / Port>>
        +createMap(container, center, zoom) MapInstanceHandle
    }
    class MapInstanceHandle {
        <<Interface>>
        +setTrailRoute(points, label)
        +setMeetingPoint(point, label)
        +enablePointSelection(callback)
        +destroy()
    }
    class LeafletMapAdapter {
        <<Adaptateur Infrastructure>>
        +createMap(container, center, zoom) MapInstanceHandle
    }

    BrowseHikesPageComponent --> HikeMapComponent : utilise
    OrganizerPageComponent --> HikeMapComponent : utilise
    HikeMapComponent --> MapProviderAdapter : injecte MAP_PROVIDER_ADAPTER
    MapProviderAdapter --> MapInstanceHandle : produit
    LeafletMapAdapter ..|> MapProviderAdapter : implémente (Leaflet + OpenStreetMap)
```
