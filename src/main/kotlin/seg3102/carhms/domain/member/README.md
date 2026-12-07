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
