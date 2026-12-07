# language: fr
Fonctionnalité: S'inscrire à une randonnée (Sign Up for Hike)
  En tant que randonneur connecté avec une adhésion active
  Je veux m'inscrire à une randonnée ouverte adaptée à mon niveau
  Afin de réserver ma place ou d'être placé en liste d'attente

  Contexte:
    Étant donné un randonneur "Luc" avec une adhésion "ACTIVE" et un niveau "INTERMEDIATE"
    Et une randonnée ouverte "Rando Collines" de niveau "ADVANCED" avec une capacité maximale de 10

  Scénario: Inscription confirmée lorsqu'une place est disponible
    Étant donné que la randonnée compte actuellement 8 inscriptions confirmées
    Quand Luc confirme son inscription à "Rando Collines"
    Alors son inscription a le statut "CONFIRMED"
    Et la randonnée compte désormais 9 participants
    Et un courriel de confirmation est envoyé à Luc
    Et un événement de domaine "RegistrationConfirmed" est émis

  Scénario: Randonnée devient complète lors de la dernière place
    Étant donné que la randonnée compte actuellement 9 inscriptions confirmées
    Quand Luc confirme son inscription à "Rando Collines"
    Alors son inscription a le statut "CONFIRMED"
    Et le statut de la randonnée bascule automatiquement à "FULL"
    Et un événement de domaine "HikeFull" est émis

  Scénario: Placement automatique en liste d'attente FIFO si complète
    Étant donné que la randonnée a le statut "FULL" avec 10 participants
    Quand Luc confirme son inscription à "Rando Collines"
    Alors son inscription a le statut "WAITLISTED"
    Et sa position dans la liste d'attente est 1
    Et Luc reçoit un courriel lui indiquant sa position d'attente
    Et un événement de domaine "RegistrationWaitlisted" est émis

  Scénario: Rejet si la difficulté dépasse de plus d'un niveau l'habileté
    Étant donné un randonneur débutant "Marc" de niveau "BEGINNER"
    Et une randonnée difficile "Montagnes Noires" de niveau "ADVANCED"
    Quand Marc tente de s'inscrire à "Montagnes Noires"
    Alors le système refuse l'inscription car la difficulté dépasse son niveau autorisé
