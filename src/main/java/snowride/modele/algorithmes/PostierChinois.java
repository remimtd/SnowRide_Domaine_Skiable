package snowride.modele.algorithmes;

import snowride.modele.domaine.DomaineSkiable;
import snowride.modele.domaine.Piste;
import snowride.modele.domaine.Point;
import snowride.modele.domaine.Troncon;
import snowride.modele.resultats.CircuitDamage;
import snowride.modele.resultats.Trajet;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

// Extension : calcule une tournée de damage (entretien) pour un ensemble de pistes.
// Le vrai problème, c'est le "postier chinois rural orienté" : passer au moins une fois sur
// certains arcs imposés et revenir au départ, avec un coût minimal. Ce problème est NP-difficile,
// donc on ne cherche pas la solution exacte. Comme décidé au livrable 3 (Tableau 5), on utilise
// l'heuristique du plus proche voisin, combinée avec Dijkstra.
// Sources : heuristique du plus proche voisin (Rosenkrantz, Stearns, Lewis, 1977, pour le voyageur
// de commerce), adaptée ici aux arcs ; Dijkstra (1959).
// Principe :
// - on part du garage et on lance Dijkstra ;
// - parmi les pistes qui restent à damer, on prend celle dont le départ est le plus proche ;
// - on y va, on la dame, puis on recommence depuis le bas de cette piste ;
// - si on passe sur une piste à damer en chemin, elle compte comme damée ;
// - à la fin, on revient au garage.
// Hypothèse : la dameuse peut rouler partout, même sur les tronçons fermés au public
// (on ignore donc l'état ouvert/fermé).
// Complexité : un Dijkstra par piste, donc O(k (V + E) log V) pour k pistes.
// Le résultat est correct mais pas forcément optimal (c'est une heuristique).
public class PostierChinois {

    // Constructeur vide, il n'y a rien à initialiser.
    // Entrée : rien
    // Sortie : rien (constructeur : il crée l'objet)
    public PostierChinois() {
    }

    // on réutilise notre Dijkstra pour tous les plus courts chemins
    private final Dijkstra dijkstra = new Dijkstra();

    // Calcule une tournée de damage.
    // Entrée : d = le domaine
    // Entrée : garage = le point de départ et de retour de la dameuse
    // Entrée : pistes = les pistes à damer
    // Sortie : le circuit de damage
    // Erreur : lance IllegalStateException si une piste ou le garage ne peut pas être atteint
    public CircuitDamage calculerCircuit(DomaineSkiable d, Point garage, Collection<Piste> pistes) {
        // critères de la dameuse : elle passe même sur les tronçons fermés
        Criteres engin = new Criteres().setIgnorerEtat(true);
        // LinkedHashSet : pas de doublons et on garde l'ordre donné (résultat toujours le même)
        Set<Piste> restantes = new LinkedHashSet<>(pistes);
        List<Piste> ordre = new ArrayList<>();    // l'ordre dans lequel les pistes sont damées
        List<Troncon> etapes = new ArrayList<>(); // tout le trajet de la dameuse
        Point courant = garage;

        while (!restantes.isEmpty()) {
            // Dijkstra depuis la position actuelle de la dameuse
            Dijkstra.Resultat r = dijkstra.executer(courant, engin, false);
            Piste prochaine = plusProchePiste(restantes, r.getDistances(), courant);
            if (prochaine == null) {
                // aucune des pistes restantes n'est atteignable : on ne peut pas finir la tournée
                throw new IllegalStateException("Pistes inatteignables depuis " + courant.getId() + " : " + restantes);
            }
            // trajet pour aller jusqu'au départ de la piste choisie
            Trajet acces = dijkstra.reconstruire(r.getPredecesseurs(), courant, prochaine.getOrigine());
            for (Troncon t : acces.getEtapes()) {
                etapes.add(t);
                if (t instanceof Piste && restantes.remove(t)) {
                    ordre.add((Piste) t); // on est passé sur une piste à damer : elle est damée au passage
                }
            }
            if (restantes.remove(prochaine)) {
                // on dame la piste choisie, et on se retrouve en bas de celle-ci
                ordre.add(prochaine);
                etapes.add(prochaine);
                courant = prochaine.getDestination();
            } else {
                // cas rare : la piste a déjà été damée en chemin, on reste au point atteint
                courant = prochaine.getOrigine();
            }
        }
        // toutes les pistes sont damées : on retourne au garage (sauf si on y est déjà)
        if (courant != garage) {
            Dijkstra.Resultat r = dijkstra.executer(courant, engin, false);
            if (!r.getPredecesseurs().containsKey(garage)) {
                throw new IllegalStateException("Retour au garage impossible depuis " + courant.getId());
            }
            etapes.addAll(dijkstra.reconstruire(r.getPredecesseurs(), courant, garage).getEtapes());
        }
        return new CircuitDamage(garage, ordre, etapes);
    }

    // Choisit, parmi les pistes restantes, celle dont le départ est le plus proche (plus proche voisin).
    // Entrée : restantes = les pistes encore à damer
    // Entrée : dist = les distances calculées par Dijkstra depuis le point courant
    // Entrée : courant = la position actuelle de la dameuse
    // Sortie : la piste la plus proche, ou null si aucune n'est atteignable
    private Piste plusProchePiste(Set<Piste> restantes, Map<Point, Double> dist, Point courant) {
        Piste meilleure = null;
        double best = Double.POSITIVE_INFINITY;
        for (Piste p : restantes) {
            // si la piste part d'ici, la distance est 0 ; sinon on prend la distance de Dijkstra
            // (null = point pas atteignable, on l'ignore)
            Double dp = p.getOrigine() == courant ? Double.valueOf(0) : dist.get(p.getOrigine());
            // "<" strict : en cas d'égalité, on garde la première piste trouvée
            if (dp != null && dp < best) {
                best = dp;
                meilleure = p;
            }
        }
        return meilleure;
    }
}
