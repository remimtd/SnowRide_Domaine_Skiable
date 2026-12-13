package snowride.modele.algorithmes;

import snowride.modele.domaine.DomaineSkiable;
import snowride.modele.domaine.Point;
import snowride.modele.domaine.Troncon;
import snowride.modele.enums.CritereOptimisation;
import snowride.modele.resultats.Trajet;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.PriorityQueue;

// Algorithme de Dijkstra : trouve le plus court chemin dans un graphe orienté
// dont les poids sont positifs ou nuls (UC1 : rechercher un itinéraire).
// Sources : E. W. Dijkstra, « A note on two problems in connexion with graphs », 1959 ;
// cours de Théorie des graphes ING2 (J. Palasi).
// Principe :
// - on garde pour chaque point la meilleure distance trouvée pour l'instant (au départ : 0 pour la source) ;
// - à chaque étape on prend le point non encore traité qui a la plus petite distance (grâce à une file de priorité) ;
// - ce point est définitif : comme les poids sont positifs, on ne pourra pas trouver mieux plus tard ;
// - on regarde ses voisins : si passer par ce point donne une distance plus petite pour un voisin,
// on met à jour la distance du voisin (c'est le "relâchement").
// Ce qu'on a adapté pour notre projet :
// - les filtres de l'usager (niveaux, pistes fermées...) sont testés au fur et à mesure avec Criteres.autorise() ;
// - comme c'est un multigraphe (plusieurs pistes peuvent relier les mêmes points), on retient le TRONÇON
// par lequel on arrive à chaque point, et pas juste le point précédent ;
// - en cas d'égalité sur le critère principal (fréquent avec "nombre de remontées"),
// on départage avec un critère secondaire (la durée, ou la distance si on optimise déjà la durée) ;
// - un mode "inverse" qui suit les arcs à l'envers : il donne la distance de chaque point VERS une cible
// (utilisé par RechercheParcours pour savoir si on peut encore revenir au départ à temps).
// Complexité : avec les listes d'adjacence et une PriorityQueue (tas binaire) : O((V + E) log V).
// Avec une matrice d'adjacence on serait en O(V²), moins bien pour un graphe avec peu d'arcs comme le nôtre.
public class Dijkstra {

    // Constructeur vide, il n'y a rien à initialiser.
    // Entrée : rien
    // Sortie : rien (constructeur : il crée l'objet)
    public Dijkstra() {
    }

    // petite marge pour comparer des double sans problème d'arrondi
    private static final double EPS = 1e-9;

    // Résultat d'une exécution de Dijkstra : la distance de chaque point et le tronçon pour y arriver.
    public static final class Resultat {
        private final Map<Point, Double> dist = new HashMap<>();       // meilleure distance connue
        private final Map<Point, Double> secondaire = new HashMap<>(); // critère secondaire (pour départager)
        private final Map<Point, Troncon> pred = new HashMap<>();      // tronçon par lequel on arrive au point

        // Crée un résultat vide.
        // Entrée : rien
        // Sortie : rien (constructeur : il crée l'objet)
        public Resultat() {
        }

        // Renvoie la distance minimale de chaque point atteint.
        // Entrée : rien
        // Sortie : les distances (selon le critère choisi : secondes, mètres ou nombre de remontées)
        public Map<Point, Double> getDistances() {
            return Collections.unmodifiableMap(dist);
        }

        // Renvoie, pour chaque point atteint, le tronçon par lequel on y arrive sur le meilleur chemin.
        // Entrée : rien
        // Sortie : les tronçons prédécesseurs
        public Map<Point, Troncon> getPredecesseurs() {
            return Collections.unmodifiableMap(pred);
        }
    }

    // Un élément de la file de priorité : un point avec sa distance.
    // Comparable : la file sort toujours en premier l'élément le plus petit.
    private static final class Entree implements Comparable<Entree> {
        final Point p;
        final double principal;
        final double secondaire;

        // Crée un élément de la file de priorité.
        // Entrée : p = un point du domaine
        // Entrée : principal = la distance pour le critère choisi
        // Entrée : secondaire = la distance pour le critère qui départage les égalités
        // Sortie : rien (constructeur : il crée l'objet)
        Entree(Point p, double principal, double secondaire) {
            this.p = p;
            this.principal = principal;
            this.secondaire = secondaire;
        }

        // Compare cet objet à un autre (pour le tri).
        // Entrée : o = l'autre élément de la file
        // Sortie : un nombre négatif, 0 ou positif
        @Override
        public int compareTo(Entree o) {
            // on compare d'abord le critère principal...
            if (Math.abs(principal - o.principal) > EPS) {
                return Double.compare(principal, o.principal);
            }
            // ...et seulement en cas d'égalité, le critère secondaire
            return Double.compare(secondaire, o.secondaire);
        }
    }

    // Cherche le meilleur chemin entre deux points en respectant les critères de l'usager.
    // S'il y a une durée ou une longueur maximale et que le meilleur chemin la dépasse, on le refuse.
    // Entrée : d = le domaine
    // Entrée : dep = le point de départ
    // Entrée : arr = le point d'arrivée
    // Entrée : c = les critères (filtres + ce qu'on optimise)
    // Sortie : le trajet trouvé, ou Optional.empty() s'il n'y en a pas
    public Optional<Trajet> plusCourtChemin(DomaineSkiable d, Point dep, Point arr, Criteres c) {
        if (dep == null || arr == null) {
            return Optional.empty();
        }
        // cas particulier : on est déjà arrivé, le trajet est vide
        if (dep == arr) {
            return Optional.of(new Trajet(dep, new ArrayList<>()));
        }
        Resultat r = executer(dep, c, false);
        // si l'arrivée n'a pas de prédécesseur, c'est qu'on ne l'a jamais atteinte
        if (!r.pred.containsKey(arr)) {
            return Optional.empty();
        }
        Trajet t = reconstruire(r.pred, dep, arr);
        // on vérifie les limites éventuelles de l'usager
        if (c.getDureeMax() != null && t.getDureeTotale() > c.getDureeMax() + EPS) {
            return Optional.empty();
        }
        if (c.getLongueurMax() != null && t.getDistanceTotale() > c.getLongueurMax() + EPS) {
            return Optional.empty();
        }
        return Optional.of(t);
    }

    // Calcule la distance de chaque point VERS une cible (on fait Dijkstra à l'envers depuis la cible).
    // Entrée : d = le domaine
    // Entrée : cible = le point d'arrivée visé
    // Entrée : c = les critères
    // Sortie : pour chaque point qui peut atteindre la cible, sa distance minimale jusqu'à elle
    public Map<Point, Double> distancesVers(DomaineSkiable d, Point cible, Criteres c) {
        return executer(cible, c, true).getDistances();
    }

    // Le cœur de l'algorithme de Dijkstra.
    // Entrée : source = le point de départ (ou la cible si on est en mode inverse)
    // Entrée : c = les critères
    // Entrée : inverse = true pour suivre les arcs à l'envers
    // Sortie : les distances et les prédécesseurs
    public Resultat executer(Point source, Criteres c, boolean inverse) {
        CritereOptimisation crit = c.getAOptimiser();
        Resultat r = new Resultat();
        // file de priorité : poll() renvoie toujours le point avec la plus petite distance
        PriorityQueue<Entree> file = new PriorityQueue<>();
        // initialisation : la source est à distance 0
        r.dist.put(source, 0.0);
        r.secondaire.put(source, 0.0);
        file.add(new Entree(source, 0, 0));

        while (!file.isEmpty()) {
            Entree e = file.poll(); // le point le plus proche pas encore traité
            Point u = e.p;
            // un même point peut être dans la file plusieurs fois (avec des anciennes distances).
            // si cette entrée est moins bonne que la distance connue, elle est périmée : on l'ignore.
            // (c'est la "suppression paresseuse" : plus simple que de retirer l'ancienne entrée de la file)
            if (e.compareTo(new Entree(u, r.dist.get(u), r.secondaire.get(u))) > 0) {
                continue;
            }
            // les voisins de u : arcs sortants (ou entrants en mode inverse)
            List<Troncon> arcs = inverse ? u.getEntrants() : u.getSortants();
            for (Troncon t : arcs) {
                // tronçon fermé ou interdit par les filtres de l'usager : on ne le prend pas
                if (!t.estAutorise(c)) {
                    continue;
                }
                Point v = inverse ? t.getOrigine() : t.getDestination();
                // nouvelle distance de v si on passe par u puis par ce tronçon
                double np = e.principal + t.getPoids(crit);
                double ns = e.secondaire + poidsSecondaire(t, crit);
                Entree candidat = new Entree(v, np, ns);
                Double dv = r.dist.get(v);
                // relâchement : si v n'a jamais été atteint, ou si ce chemin est meilleur, on met à jour
                if (dv == null || candidat.compareTo(new Entree(v, dv, r.secondaire.get(v))) < 0) {
                    r.dist.put(v, np);
                    r.secondaire.put(v, ns);
                    r.pred.put(v, t); // on retient par quel tronçon on arrive à v
                    file.add(candidat);
                }
            }
        }
        return r;
    }

    // Critère secondaire pour départager deux chemins égaux : la distance si on optimise la durée, sinon la durée.
    // Entrée : t = un tronçon (piste ou remontée)
    // Entrée : crit = le critère principal
    // Sortie : le poids secondaire du tronçon
    private double poidsSecondaire(Troncon t, CritereOptimisation crit) {
        return crit == CritereOptimisation.DUREE ? t.getLongueur() : t.getDuree();
    }

    // Reconstruit le chemin trouvé : on part de l'arrivée et on remonte les tronçons prédécesseurs
    // jusqu'au départ, puis on remet la liste dans le bon ordre.
    // Entrée : pred = le tronçon prédécesseur de chaque point
    // Entrée : dep = le point de départ
    // Entrée : arr = le point d'arrivée
    // Sortie : le trajet du départ à l'arrivée
    public Trajet reconstruire(Map<Point, Troncon> pred, Point dep, Point arr) {
        List<Troncon> etapes = new ArrayList<>();
        Point courant = arr;
        while (courant != dep) {
            Troncon t = pred.get(courant);
            if (t == null) {
                throw new IllegalStateException("Chemin incomplet vers " + arr);
            }
            etapes.add(t);
            courant = t.getOrigine(); // on recule d'un tronçon
        }
        // on a ajouté les étapes de la fin vers le début, donc on inverse la liste
        Collections.reverse(etapes);
        return new Trajet(dep, etapes);
    }

    // Quand il n'y a pas d'itinéraire, explique pourquoi en trouvant le "critère bloquant"
    // (demandé dans l'UC1). Le principe : on enlève les contraintes une par une
    // et on regarde à partir de quand un chemin apparaît.
    // Entrée : d = le domaine
    // Entrée : dep = le départ
    // Entrée : arr = l'arrivée
    // Entrée : c = les critères de l'usager
    // Sortie : un message qui explique ce qui bloque
    public String diagnostiquer(DomaineSkiable d, Point dep, Point arr, Criteres c) {
        // étape 1 : sans aucun filtre de l'usager (seulement les fermetures réelles)
        Criteres seulementEtat = new Criteres().setAOptimiser(c.getAOptimiser());
        Optional<Trajet> sansFiltre = plusCourtChemin(d, dep, arr, seulementEtat);
        if (sansFiltre.isEmpty()) {
            // même sans filtre ça ne marche pas : on essaie en ignorant aussi les fermetures
            Optional<Trajet> ignoreEtat = plusCourtChemin(d, dep, arr,
                    new Criteres(seulementEtat).setIgnorerEtat(true));
            if (ignoreEtat.isEmpty()) {
                // aucun chemin dans le graphe, même avec tout ouvert
                return "aucun chemin n'existe dans le domaine de " + dep.getId() + " vers " + arr.getId()
                        + " (même avec tout ouvert)";
            }
            // le problème vient des fermetures : on liste celles qui bloquent le chemin
            List<String> fermes = new ArrayList<>();
            for (Troncon t : ignoreEtat.get().getEtapes()) {
                if (!t.estOuvert()) {
                    fermes.add(t.getId());
                }
            }
            return "état du domaine : " + arr.getId() + " est inaccessible depuis " + dep.getId()
                    + " avec les éléments ouverts (fermeture(s) bloquante(s) : " + String.join(", ", fermes) + ")";
        }
        // étape 2 : avec les filtres de l'usager mais sans les limites de durée / longueur
        Criteres sansDuree = new Criteres(c).setDureeMax(null).setLongueurMax(null);
        Optional<Trajet> filtres = plusCourtChemin(d, dep, arr, sansDuree);
        if (filtres.isEmpty()) {
            // ce sont les filtres qui bloquent : on teste en retirant le filtre de niveau, puis celui des remontées
            boolean niveauBloque = !c.getNiveaux().isEmpty()
                    && plusCourtChemin(d, dep, arr, new Criteres(sansDuree).setNiveaux(null)).isPresent();
            boolean typeBloque = !c.getTypesRemontees().isEmpty()
                    && plusCourtChemin(d, dep, arr, new Criteres(sansDuree).setTypesRemontees(null)).isPresent();
            if (niveauBloque && typeBloque) {
                return "niveau de piste " + c.getNiveaux() + " ou type de remontée " + c.getTypesRemontees()
                        + " (relâcher l'un des deux suffit)";
            }
            if (niveauBloque) {
                return "niveau de piste : aucune solution avec seulement " + c.getNiveaux();
            }
            if (typeBloque) {
                return "type de remontée : aucune solution avec seulement " + c.getTypesRemontees();
            }
            // il faut retirer les deux filtres en même temps pour trouver un chemin
            return "combinaison du niveau de piste " + c.getNiveaux() + " et du type de remontée "
                    + c.getTypesRemontees();
        }
        // étape 3 : un chemin existe avec les filtres, donc c'est la limite de durée ou de longueur qui bloque
        Trajet t = filtres.get();
        if (c.getDureeMax() != null && t.getDureeTotale() > c.getDureeMax()) {
            return String.format("durée maximale : le meilleur itinéraire dure %.0f s > %d s",
                    t.getDureeTotale(), c.getDureeMax());
        }
        if (c.getLongueurMax() != null && t.getDistanceTotale() > c.getLongueurMax()) {
            return String.format("longueur maximale : le meilleur itinéraire mesure %.0f m > %.0f m",
                    t.getDistanceTotale(), c.getLongueurMax());
        }
        return "cause inconnue";
    }
}
