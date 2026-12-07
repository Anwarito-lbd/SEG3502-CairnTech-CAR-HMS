# language: fr
Fonctionnalité: Enregistrer un randonneur (Register Hiker)
  En tant que membre du club ayant reçu un code d'invitation
  Je veux m'enregistrer comme randonneur dans le CAR-HMS
  Afin de pouvoir m'inscrire aux randonnées organisées par le club

  Contexte:
    Étant donné qu'un code d'invitation valide "INV-2026-99" a été émis pour le courriel "sophie.b@example.ca"

  Scénario: Enregistrement réussi d'un randonneur majeur
    Quand un membre soumet le formulaire d'enregistrement avec :
      | codeInvitation    | INV-2026-99         |
      | courriel          | sophie.b@example.ca |
      | prenom            | Sophie              |
      | nom               | Bernard             |
      | telephone         | 613-555-0144        |
      | adresse           | 123 Rue Principale  |
      | dateNaissance     | 1998-05-14          |
      | contactUrgenceNom | Paul Bernard        |
      | contactUrgenceTel | 613-555-0199        |
      | niveauHabileté    | INTERMEDIATE        |
      | dechargeAcceptee  | true                |
    Alors le compte randonneur est créé avec un statut d'adhésion "ACTIVE"
    Et le code d'invitation "INV-2026-99" devient utilisé et non réutilisable
    Et un compte utilisateur actif avec le rôle "HIKER" est ouvert
    Et un événement de domaine "MemberRegistered" est émis
    Et un événement de domaine "AccountOpened" est émis
    Et un événement de domaine "InvitationCodeUsed" est émis

  Scénario: Enregistrement d'un randonneur mineur avec tuteur légal
    Quand un membre âgé de 16 ans soumet son inscription avec la décharge signée par son tuteur légal "Claire Bernard"
    Alors le compte randonneur est créé avec succès
    Et le nom du tuteur légal "Claire Bernard" est consigné dans le dossier

  Scénario: Échec de l'enregistrement d'un randonneur mineur sans tuteur légal
    Quand un membre âgé de 16 ans soumet son inscription sans nom de tuteur légal
    Alors le système rejette l'inscription avec un message d'erreur
    Et aucun compte randonneur n'est créé

  Scénario: Échec si le code d'invitation est invalide ou déjà utilisé
    Quand un utilisateur tente de s'inscrire avec le code "CODE-INCONNU"
    Alors le système rejette l'inscription avec un message d'erreur
    Et aucun compte randonneur n'est créé
