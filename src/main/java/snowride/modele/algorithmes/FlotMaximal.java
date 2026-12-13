package snowride.modele.algorithmes;

import snowride.modele.domaine.DomaineSkiable;
import snowride.modele.domaine.Point;
import snowride.modele.domaine.Remontee;
import snowride.modele.domaine.Troncon;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

// Flot maximal entre deux points : combien de skieurs par heure peuvent aller d'un point à un autre,
// vu la capacité des remontées. Sert à trouver les goulots d'étranglement.
// Algorithme : Edmonds-Karp (c'est Ford-Fulkerson où les chemins sont trouvés avec un BFS).
// Sources : J. Edmonds, R. Karp, J. ACM, 1972 ; Cormen et al., Introduction to Algorithms, ch. 26.
// Comment on modélise le domaine :
// - une remontée ouverte a pour capacité son débit (personnes par heure) ;
// - une piste ouverte a une capacité "infinie" (on considère qu'une piste ne limite pas le passage) ;
// - un tronçon fermé a une capacité de 0.
// Principe :
// - tant qu'il existe un chemin de la source au puits où on peut encore faire passer du monde
// (dans le "graphe résiduel"), on fait passer le maximum possible sur ce chemin ;
// - quand il n'y a plus de chemin, on a le flot maximal.
// - Bonus (théorème flot-max / coupe-min) : les points encore atteignables depuis la source forment
// un ensemble S. Les remontées qui sortent de S sont saturées : c'est la "coupe minimale",
// autrement dit les goulots qui limitent le débit.
// Complexité : O(V · E²).
public class FlotMaximal {

    // Constructeur vide, il n'y a rien à initialiser.
    // Entrée : rien
    // Sortie : rien (constructeur : il crée l'objet)
    public FlotMaximal() {
    }

    // Valeur utilisée pour représenter une capacité infinie (pour les pistes).
    public static final double INFINI = 1e12;

    // Un arc du graphe résiduel.
    // Chaque tronçon donne 2 arcs : l'arc normal, et un arc "inverse" qui permet d'annuler
    // du flot envoyé avant si on trouve un meilleur chemin plus tard.
    private static final class Arc {
        final Point de;
        final Point vers;
        final Troncon troncon;
        double capacite; // le maximum qu'on peut faire passer
        double flot;     // ce qu'on fait passer actuellement
        Arc inverse;     // l'arc dans l'autre sens

        // Crée un arc du graphe résiduel (le flot commence à 0).
        // Entrée : de = le point de départ
        // Entrée : vers = le point d'arrivée
        // Entrée : troncon = le tronçon d'origine
        // Entrée : capacite = la capacité de l'arc
        // Sortie : rien (constructeur : il crée l'objet)
        Arc(Point de, Point vers, Troncon troncon, double capacite) {
            this.de = de;
            this.vers = vers;
            this.troncon = troncon;
            this.capacite = capacite;
        }

        // Ce qu'on peut encore faire passer sur cet arc.
        // Entrée : rien
        // Sortie : la capacité restante (capacité - flot)
        double residuel() {
            return capacite - flot;
        }
    }

    private final Map<Remontee, Double> flot = new LinkedHashMap<>(); // flot final sur chaque remontée
    private final Map<Point, List<Arc>> adjacence = new HashMap<>();   // le graphe résiduel (listes d'adjacence)
    private final List<Remontee> coupe = new ArrayList<>();            // les remontées de la coupe minimale
    private Point source; // d'où partent les skieurs
    private Point puits;  // où ils veulent aller

    // Calcule le flot maximal de la source vers le puits.
    // Entrée : d = le domaine
    // Entrée : source = le point de départ (ex. l'entrée du domaine)
    // Entrée : puits = le point d'arrivée (ex. le sommet du domaine)
    // Sortie : le flot maximal en personnes par heure (infini si on peut y aller uniquement par des pistes)
    public double calculer(DomaineSkiable d, Point source, Point puits) {
        this.source = source;
        this.puits = puits;
        construireReseau(d);
        double total = 0;
        if (source == puits) {
            return Double.POSITIVE_INFINITY;
        }
        List<Arc> chemin;
        // tant qu'on trouve un chemin où on peut encore faire passer du monde...
        while ((chemin = cheminAugmentant()) != null) {
            // ...on cherche combien on peut envoyer : c'est l'arc le plus "serré" du chemin qui limite
            double delta = Double.POSITIVE_INFINITY;
            for (Arc a : chemin) {
                delta = Math.min(delta, a.residuel());
            }
            // on envoie delta sur tout le chemin (et on met l'inverse à jour pour pouvoir l'annuler si besoin)
            for (Arc a : chemin) {
                a.flot += delta;
                a.inverse.flot -= delta;
            }
            total += delta;
            // si le total devient "infini", il y a un chemin uniquement avec des pistes : inutile de continuer
            if (total >= INFINI) {
                break;
            }
        }
        // on note le flot final qui passe par chaque remontée
        for (List<Arc> arcs : adjacence.values()) {
            for (Arc a : arcs) {
                if (a.troncon instanceof Remontee && a.capacite > 0) {
                    flot.put((Remontee) a.troncon, a.flot);
                }
            }
        }
        calculerCoupe();
        return total >= INFINI ? Double.POSITIVE_INFINITY : total;
    }

    // Construit le graphe résiduel à partir du domaine : 2 arcs par tronçon (normal + inverse).
    // Entrée : d = le domaine skiable
    // Sortie : rien
    private void construireReseau(DomaineSkiable d) {
        // on vide tout, au cas où l'objet a déjà servi pour un autre calcul
        adjacence.clear();
        flot.clear();
        coupe.clear();
        for (Point p : d.getPoints()) {
            adjacence.put(p, new ArrayList<>());
        }
        for (Troncon t : d.getTroncons()) {
            // capacité : 0 si fermé, débit pour une remontée, "infini" pour une piste
            double cap = 0;
            if (t.estOuvert()) {
                cap = (t instanceof Remontee) ? ((Remontee) t).getCapacite() : INFINI;
            }
            Arc a = new Arc(t.getOrigine(), t.getDestination(), t, cap); // arc normal
            Arc r = new Arc(t.getDestination(), t.getOrigine(), t, 0);   // arc inverse (capacité 0 au départ)
            a.inverse = r;
            r.inverse = a;
            adjacence.get(t.getOrigine()).add(a);
            adjacence.get(t.getDestination()).add(r);
        }
    }

    // Cherche un chemin de la source au puits dans le graphe résiduel avec un BFS
    // (on ne passe que par des arcs où on peut encore faire passer du monde).
    // Le BFS donne le chemin avec le moins d'arcs : c'est ce qui différencie Edmonds-Karp de Ford-Fulkerson.
    // Entrée : rien
    // Sortie : la liste des arcs du chemin, ou null s'il n'y en a plus
    private List<Arc> cheminAugmentant() {
        Map<Point, Arc> pred = new HashMap<>(); // l'arc par lequel on arrive à chaque point
        Set<Point> vus = new HashSet<>();
        Deque<Point> file = new ArrayDeque<>();
        file.add(source);
        vus.add(source);
        // on s'arrête dès qu'on a atteint le puits
        while (!file.isEmpty() && !vus.contains(puits)) {
            Point u = file.poll();
            for (Arc a : adjacence.get(u)) {
                // on ne prend que les arcs pas encore pleins, vers des points pas encore vus
                if (a.residuel() > 1e-9 && vus.add(a.vers)) {
                    pred.put(a.vers, a);
                    file.add(a.vers);
                }
            }
        }
        if (!vus.contains(puits)) {
            return null; // plus aucun chemin : le flot est maximal
        }
        // on reconstruit le chemin en partant du puits et en remontant les prédécesseurs
        List<Arc> chemin = new ArrayList<>();
        for (Point p = puits; p != source; p = pred.get(p).de) {
            chemin.add(pred.get(p));
        }
        Collections.reverse(chemin); // on le remet dans le sens source → puits
        return chemin;
    }

    // Trouve la coupe minimale une fois le flot maximal calculé.
    // Entrée : rien
    // Sortie : rien
    private void calculerCoupe() {
        // BFS depuis la source dans le graphe résiduel : S = les points qu'on peut encore atteindre
        Set<Point> s = new HashSet<>();
        Deque<Point> file = new ArrayDeque<>();
        s.add(source);
        file.add(source);
        while (!file.isEmpty()) {
            Point u = file.poll();
            for (Arc a : adjacence.get(u)) {
                if (a.residuel() > 1e-9 && s.add(a.vers)) {
                    file.add(a.vers);
                }
            }
        }
        // les remontées qui vont d'un point de S vers un point hors de S sont pleines : ce sont les goulots
        for (List<Arc> arcs : adjacence.values()) {
            for (Arc a : arcs) {
                if (a.capacite > 0 && a.troncon instanceof Remontee
                        && s.contains(a.de) && !s.contains(a.vers)) {
                    coupe.add((Remontee) a.troncon);
                }
            }
        }
    }

    // Renvoie les remontées de la coupe minimale (les goulots). À appeler après calculer().
    // Entrée : rien
    // Sortie : les remontées qui limitent le débit
    public List<Remontee> getCoupeMinimale() {
        return Collections.unmodifiableList(coupe);
    }

    // Renvoie le flot qui passe par chaque remontée. À appeler après calculer().
    // Entrée : rien
    // Sortie : le flot (personnes par heure) de chaque remontée
    public Map<Remontee, Double> getFlot() {
        return Collections.unmodifiableMap(flot);
    }
}
