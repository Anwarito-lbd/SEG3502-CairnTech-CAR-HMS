# Sous-domaine de support : `member`

Conception : Manassé (Équipe CairnTech).

- **Racine d'agrégat** : `Member`
- **Entité interne** : `LeaderCertification`
- **Objets-valeurs** : `Address`, `EmergencyContact`, `LegalGuardian`, `LiabilityWaiver`, `MembershipStatus`, `SkillLevel`, `MemberEligibility`
- **Fabriques (interfaces)** : `MemberFactory`, `CertificationFactory`
- **Dépôt (interface)** : `MemberRepository`
- **Service de domaine** : `MemberRegistrationPolicy`
- **Façade** : `MemberFacade` / `MemberFacadeImpl`
- **Événements** : `MemberRegistered`, `MemberProfileUpdated`, `MembershipStatusChanged`, `SkillLevelChanged`, `LeaderCertificationAssigned`

## Hypothèses associées

- **HM01** : chaque membre possède un identifiant `UUID` unique.
- **HM03** : un membre possède au maximum une certification courante de chef de randonnée (`LeaderCertification`).
- **HM05** : l'ouverture du compte (`openAccount`) est déclenchée comme opération interne lors de l'enregistrement du randonneur (UC06).
- **HM07** : les données personnelles du membre sont isolées des données d'authentification (`identity`), reliées uniquement par `memberId`.
- **HM08** : les événements de domaine ne sont publiés qu'après persistance réussie dans `MemberRepository`.
- **HM10** : la création du membre, l'ouverture du compte et la consommation du code d'invitation restent atomiquement cohérentes en cas d'échec.

## Invariants métier

- **`Member`** : prénom, nom et numéro de téléphone obligatoires ; adresse courriel valide (contenant `@`) et unique dans le dépôt ; statut initial `ACTIVE` à l'inscription.
- **Objets-valeurs du profil** : `Address` exige une rue non vide ; `EmergencyContact` exige un nom et un téléphone non vides ; `LegalGuardian` exige un nom non vide ; `LiabilityWaiver` enregistre l'horodatage d'acceptation de la décharge.
- **Politique d'inscription (`MemberRegistrationPolicy`)** : date de naissance non future, acceptation obligatoire de la décharge de responsabilité (`waiverAccepted = true`) et présence obligatoire d'un tuteur légal (`LegalGuardian`) pour tout randonneur mineur (< 18 ans).
- **`LeaderCertification`** : numéro de certification non vide ; `expiresAt` strictement postérieure à `issuedAt` ; validité évaluée inclusivement par `isValidOn(date)`. Lors de son attribution (UC07), la certification ne doit pas déjà être expirée à la date courante et seul un administrateur peut l'approuver.
- **`SkillLevel`** : échelle ordinale `BEGINNER (1) < INTERMEDIATE (2) < ADVANCED (3) < EXPERT (4)` appliquant $D \le L + 1$ (`canAttempt`) et $\text{niveau certifié} \ge D$ (`canLead`).
- **Autorisations administratives** : `updateMembershipStatus` et `assignLeaderCertification` vérifient `IdentityFacade.isAdmin(...)` avant toute modification d'état.

## Décisions de conception

- `LeaderCertification` est modélisée comme entité interne de l'agrégat `Member` (multiplicité `0..1`) afin que l'attribution et le remplacement d'une certification restent sous le contrôle exclusif de la racine d'agrégat.
- En cas d'échec de `IdentityFacade.openAccount(...)` pendant `registerHiker`, `MemberFacadeImpl` exécute une suppression compensatoire (`memberRepository.deleteById(member.id)`) pour respecter HM10.
- Lors de l'attribution d'une certification valide, `MemberFacadeImpl` attribue automatiquement le rôle `Role.HIKE_LEADER` au compte associé via `IdentityFacade.assignRole(...)`.
- Lors d'une baisse de `SkillLevel` dans `updateProfile`, l'événement `SkillLevelChanged` est émis sans annuler les inscriptions existantes ; la couche application (UC07) délègue ensuite l'envoi d'un avertissement au sous-domaine `hike`.
