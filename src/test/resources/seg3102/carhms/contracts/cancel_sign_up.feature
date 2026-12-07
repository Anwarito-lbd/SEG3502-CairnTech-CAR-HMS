# language: fr
Fonctionnalité: Annuler une inscription (Cancel Sign-Up)
  En tant que randonneur inscrit à une randonnée
  Je veux annuler mon inscription avant la date limite d'inscription
  Afin de libérer ma place ou de me retirer de la liste d'attente

  Contexte:
    Étant donné une randonnée "Boucle du Castor" dont la date limite d'inscription est dans 5 jours

  Scénario: Annulation avec promotion automatique du premier en liste d'attente
    Étant donné que la randonnée est "FULL" avec 10 places prises
    Et que le randonneur "Alice" a une inscription confirmée
    Et que le randonneur "Bob" est en position 1 sur la liste d'attente
    Quand Alice annule son inscription
    Alors l'inscription d'Alice passe au statut "CANCELLED"
    Et l'inscription de Bob passe automatiquement au statut "CONFIRMED"
    Et Bob reçoit un courriel notifiant sa confirmation automatique
    Et la randonnée conserve son statut "FULL"
    Et un événement de domaine "RegistrationCancelled" est émis
    Et un événement de domaine "RegistrationPromoted" est émis

  Scénario: Annulation dans une randonnée sans liste d'attente
    Étant donné que la randonnée était "FULL" sans aucun randonneur en liste d'attente
    Et qu'un randonneur confirmé annule son inscription
    Alors le statut de la randonnée redevient "OPEN"
    Et 1 place devient disponible pour d'autres membres
    Et un événement de domaine "HikeReopened" est émis

  Scénario: Refus d'annulation si la date limite d'inscription est dépassée
    Étant donné une randonnée dont la date limite d'inscription est passée
    Quand un randonneur tente d'annuler son inscription
    Alors le système refuse l'annulation car la randonnée est fermée
