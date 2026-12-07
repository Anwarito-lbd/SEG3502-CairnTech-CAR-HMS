# Sous-domaine générique : `identity`

Conception : Manassé (Équipe CairnTech).

- **Racines d'agrégats** : `Account`, `InvitationCode`
- **Objets-valeurs** : `PasswordHash`, `Role`
- **Fabriques (interfaces)** : `AccountFactory`, `InvitationCodeFactory`
- **Dépôts (interfaces)** : `AccountRepository`, `InvitationRepository`
- **Façade** : `IdentityFacade` / `IdentityFacadeImpl`
- **Événements** : `AccountOpened`, `InvitationCodeUsed`
