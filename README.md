# 🎿 SnowRide - Modélisation d'un domaine skiable

Notes : 
### Architecture du projet
- `DomaineSkiable` : graphe et gestion globale de la station.
- `Piste` et `Remontee` : modélisation des liaisons, durées de trajet et niveaux de difficulté.
- `Criteres` et `Trajet` : calcul du plus court chemin avec filtres
- `Personnel` : gestion des ouvertures/fermetures et de l'état des pistes.

### Notes de conception
- **Choix du modèle de graphe** : représentation par listes d'adjacence pour optimiser le parcours lors de la recherche d'itinéraire.
- **Pondération des arcs** : prise en compte du temps de trajet réel
- **Gestion des contraintes** : filtrage dynamique des arcs avant l'exécution de l'algorithme de plus court chemin

### Extension choisi : entretien des pistes


### Algorithmes !!
Notre domaine skiable : modélisé par un **graphe orienté pondéré**, stocké sous forme de **listes d'adjacence**

| Problème | Algorithme | Complexité |
| :--- | :--- | :--- |
| **Itinéraire entre deux points A et B** | Dijkstra | $O((V + E) \log V)$ avec $V$ sommets et $E$ arêtes |
| **Parcours de glisse** | DFS récursif | Exponentielle au pire, bornée par `dureeMax` |
| **Impact d'une fermeture** | Deux BFS depuis les entrées | Temps : $O(V + E)$ \| Mémoire : $O(V)$ |
| **Entretien des pistes** | Plus proche voisin + Dijkstra | Temps : $O(k(V + E) \log V)$ pour $k$ pistes |


avec V = sommets et E = arcs

