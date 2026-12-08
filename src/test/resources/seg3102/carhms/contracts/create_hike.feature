# language: fr
Fonctionnalité: Créer une randonnée (Create Hike)
  En tant qu'organisateur de randonnée certifié
  Je veux créer une nouvelle randonnée sur un sentier autorisé de la CCN
  Afin de proposer un événement aux membres du club

  Contexte:
    Étant donné un organisateur "Éric" avec une certification valide jusqu'au "2027-01-01" de niveau "ADVANCED"
    Et un sentier réel de la CCN "Sentier des Loups" de difficulté "INTERMEDIATE" ouvert toute l'année

  Scénario: Création réussie d'une randonnée valide
    Quand Éric soumet la création de randonnée avec :
      | titre                 | Randonnée des Couleurs |
      | sentier               | Sentier des Loups      |
      | dateHeureDebut        | 2026-10-30T09:30:00    |
      | dureePrevueMinutes    | 180                    |
      | dateLimiteInscription | 2026-10-25T18:00:00    |
      | capacite              | 15                     |
    Alors la randonnée est enregistrée avec succès avec le statut "OPEN"
    Et un identifiant unique lui est attribué
    Et les membres peuvent désormais s'y inscrire
    Et un événement de domaine "HikeCreated" est émis

  Scénario: Création d'une randonnée avec point de rencontre choisi sur la carte (Bonus)
    Quand Éric soumet la création de randonnée avec :
      | titre                   | Randonnée Belvédère Loups |
      | sentier                 | Sentier des Loups         |
      | dateHeureDebut          | 2026-10-30T09:30:00       |
      | dureePrevueMinutes      | 180                       |
      | dateLimiteInscription   | 2026-10-25T18:00:00       |
      | capacite                | 12                        |
      | pointRencontreLatitude  | 45.5192                   |
      | pointRencontreLongitude | -75.9514                  |
    Alors la randonnée est enregistrée avec succès avec le statut "OPEN"
    Et le point de rencontre enregistré correspond aux coordonnées "45.5192" et "-75.9514"
    Et un événement de domaine "HikeCreated" est émis

  Scénario: Échec si la date limite précède de plus de 2 semaines la randonnée
    Quand Éric tente de fixer la date limite à "2026-10-10" pour une randonnée le "2026-10-30" (20 jours d'écart)
    Alors le système refuse la création car la date limite précède la randonnée de plus de 2 semaines

  Scénario: Échec si la certification de l'organisateur expire avant la date de la randonnée
    Étant donné que la certification d'Éric expire le "2026-10-20"
    Quand Éric tente de créer une randonnée pour le "2026-10-30"
    Alors le système rejette la création car sa certification sera expirée

  Scénario: Échec si la difficulté du sentier dépasse le niveau d'organisateur
    Étant donné un sentier très difficile "Luskville Falls" de niveau "EXPERT"
    Quand Éric (niveau organisateur ADVANCED) tente de créer une randonnée sur "Luskville Falls"
    Alors le système rejette la création car la difficulté du sentier dépasse son niveau certifié
