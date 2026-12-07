# language: fr
Fonctionnalité: Parcourir les randonnées ouvertes (Browse Hikes)
  En tant que visiteur ou randonneur connecté
  Je veux consulter les randonnées ouvertes et filtrer selon mes critères
  Afin de trouver des événements adaptés à mes disponibilités et à mes habiletés

  Contexte:
    Étant donné que la date actuelle est "2026-10-15"
    Et que les randonnées suivantes sont enregistrées dans le système :
      | id | titre                | sentier             | date       | difficulte   | statut | places |
      | h1 | Découverte automnale | Sentier des Loups   | 2026-10-20 | INTERMEDIATE | OPEN   | 8      |
      | h2 | Crête des Pins       | Sentier de la Crête | 2026-10-22 | ADVANCED     | FULL   | 0      |
      | h3 | Balade du Lac        | Boucle du Lac       | 2026-10-25 | BEGINNER     | OPEN   | 12     |

  Scénario: Consultation de toutes les randonnées ouvertes triées par date
    Quand un visiteur consulte la liste des randonnées ouvertes
    Alors le système affiche 3 randonnées triées par date chronologique
    Et chaque entrée indique le sentier, l'organisateur, la difficulté et les places restantes

  Scénario: Recherche par nom de sentier
    Quand un utilisateur recherche des randonnées sur le sentier "Sentier des Loups"
    Alors le système retourne uniquement la randonnée "Découverte automnale"

  Scénario: Filtrage adapté au niveau d'habileté d'un randonneur connecté
    Étant donné qu'un randonneur connecté a un niveau d'habileté "BEGINNER"
    Quand il consulte les randonnées adaptées à son profil
    Alors le système affiche les randonnées de difficulté "BEGINNER" et "INTERMEDIATE"
    Mais le système n'inclut pas la randonnée "Crête des Pins" de niveau "ADVANCED"
