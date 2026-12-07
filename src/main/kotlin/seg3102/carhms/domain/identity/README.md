# Sous-domaine générique : `identity`

Conception : Manassé (Équipe CairnTech).

- **Racines d'agrégats** : `Account`, `InvitationCode`
- **Objets-valeurs** : `PasswordHash`, `Role`
- **Fabriques (interfaces)** : `AccountFactory`, `InvitationCodeFactory`
- **Dépôts (interfaces)** : `AccountRepository`, `InvitationRepository`
- **Façade** : `IdentityFacade` / `IdentityFacadeImpl`
- **Événements** : `AccountOpened`, `InvitationCodeUsed`

## Hypothèses associées

- **HM02** : un membre possède au maximum un compte utilisateur (`Account`).
- **HM04** : `InvitationCode` est une racine d'agrégat indépendante dotée de son propre cycle de vie (émis puis consommé).
- **HM05** : `openAccount` est une opération interne appelée par UC06 (`RegisterHiker`) et non un cas d'utilisation autonome.
- **HM07** : `Account` référence le membre uniquement par `memberId` (aucune dépendance directe à l'agrégat `Member`).
- **HM08** : `AccountOpened` et `InvitationCodeUsed` sont publiés uniquement après persistance réussie.
- **HM10** : l'ouverture du compte et la consommation du code d'invitation participent à la cohérence atomique de l'inscription.

## Invariants métier

- **`Account`** : courriel valide (contenant `@`) et unique dans `AccountRepository` ; empreinte `PasswordHash` non vide obligatoire ; ensemble de rôles non vide obligatoire (un compte doit toujours posséder au moins un `Role`, initialisé à `Role.HIKER` lors de l'ouverture).
- **`InvitationCode`** : code non vide et courriel associé valide (contenant `@`) ; la validation (`isValid(email)`) vérifie que le code n'a pas encore été utilisé (`!used`) et que le courriel correspond (comparaison insensible à la casse après suppression des espaces superflus) ; un code est à usage unique et tout second appel à `markAsUsed()` lève une `DomainException`.
- **Contrôle du rôle administrateur (`isAdmin`)** : un identifiant n'est reconnu administrateur que si son compte est actif (`active == true`) et possède `Role.ADMIN`.

## Décisions de conception

- `Account` et `InvitationCode` forment deux agrégats distincts : un code d'invitation est émis par l'administration avant la création du compte et doit pouvoir être validé indépendamment via `InvitationRepository`.
- La façade `IdentityFacade` expose une validation préalable (`validateInvitation`) ainsi que l'ouverture atomique (`openAccount`) afin d'éviter la création inutile d'un membre lorsque le code d'invitation est invalide, déjà utilisé ou associé à un autre courriel.
- L'attribution ultérieure du rôle `Role.HIKE_LEADER` (lorsqu'un administrateur enregistre une certification en UC07) passe exclusivement par `IdentityFacade.assignRole(memberId, Role.HIKE_LEADER)`.
