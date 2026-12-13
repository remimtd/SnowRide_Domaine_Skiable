package snowride.modele.algorithmes;

import snowride.modele.domaine.DomaineSkiable;
import snowride.modele.domaine.Point;
import snowride.modele.domaine.Troncon;
import snowride.modele.resultats.ResultatAccessibilite;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

// Analyse de l'accessibilité du domaine (UC4 : impact d'une fermeture).
// Algorithme utilisé : le parcours en largeur (BFS).
// Sources : cours de Théorie des graphes ING2 ; Cormen et al., Introduction to Algorithms, ch. 22.2.
// Idée : les skieurs arrivent par les entrées du domaine (les fronts de neige).
// - On fait un BFS "vers l'avant" depuis les entrées, en suivant les tronçons ouverts :
// on obtient les points qu'on peut atteindre. Tous les autres sont INACCESSIBLES.
// - On fait un BFS "à l'envers" depuis les entrées (on remonte les arcs) :
// on obtient les points d'où on peut revenir à une entrée. Un point qu'on peut atteindre
// mais d'où on ne peut pas revenir est un PIÈGE.
// Pour simuler une fermeture, on fait ces calculs avant et après en ignorant les tronçons "fermés",
// sans rien modifier dans le vrai domaine, et on garde seulement la différence.
// Pourquoi un BFS et pas Dijkstra : ici on veut juste savoir SI un point est atteignable,
// la distance ne nous intéresse pas. Un BFS suffit et il est plus simple.
// Complexité : O(V + E) pour un parcours (V = nombre de points, E = nombre de tronçons).
public class AnalyseAccessibilite {

    // Constructeur vide, il n'y a rien à initialiser.
    // Entrée : rien
    // Sortie : rien (constructeur : il crée l'objet)
    public AnalyseAccessibilite() {
    }

    // Analyse le domaine tel qu'il est en ce moment (avec les vraies fermetures).
    // Entrée : d = le domaine
    // Sortie : les points inaccessibles et les pièges
    public ResultatAccessibilite analyser(DomaineSkiable d) {
        // aucun tronçon exclu en plus : on prend juste l'état réel
        Etat e = calculer(d, Collections.emptySet());
        return new ResultatAccessibilite(e.inaccessibles, e.pieges, e.inutilisables, new ArrayList<>());
    }

    // Simule la fermeture de un ou plusieurs tronçons et renvoie seulement ce qui CHANGE
    // à cause de cette fermeture. Le vrai domaine n'est pas modifié.
    // Entrée : d = le domaine
    // Entrée : fermes = les tronçons dont on simule la fermeture
    // Sortie : l'impact de la fermeture
    public ResultatAccessibilite simulerFermeture(DomaineSkiable d, Collection<Troncon> fermes) {
        Set<Troncon> exclus = new HashSet<>(fermes);
        // on calcule la situation avant et après la fermeture
        Etat avant = calculer(d, Collections.emptySet());
        Etat apres = calculer(d, exclus);

        // on garde uniquement les nouveaux points inaccessibles
        // (s'ils étaient déjà inaccessibles avant, ce n'est pas la faute de cette fermeture)
        Set<Point> inacc = new LinkedHashSet<>(apres.inaccessibles);
        inacc.removeAll(avant.inaccessibles);
        // pareil pour les pièges ; on enlève aussi ceux qui sont déjà comptés comme inaccessibles
        Set<Point> pieges = new LinkedHashSet<>(apres.pieges);
        pieges.removeAll(avant.pieges);
        pieges.removeAll(inacc);
        // tronçons qui ne servent plus à rien (on ne compte pas ceux qu'on vient de fermer)
        List<Troncon> inutil = new ArrayList<>(apres.inutilisables);
        inutil.removeAll(avant.inutilisables);
        inutil.removeAll(exclus);
        return new ResultatAccessibilite(inacc, pieges, inutil, new ArrayList<>(fermes));
    }

    // Petite classe interne pour regrouper les résultats intermédiaires d'un calcul.
    private static final class Etat {
        Set<Point> inaccessibles = new LinkedHashSet<>();
        Set<Point> pieges = new LinkedHashSet<>();
        List<Troncon> inutilisables = new ArrayList<>();
    }

    // Fait les deux BFS et classe chaque point.
    // Entrée : d = le domaine
    // Entrée : exclus = tronçons à considérer comme fermés (simulation)
    // Sortie : les points inaccessibles, les pièges et les tronçons inutilisables
    private Etat calculer(DomaineSkiable d, Set<Troncon> exclus) {
        Etat e = new Etat();
        // BFS vers l'avant : où peut-on aller depuis les entrées ?
        Set<Point> atteignables = parcoursLargeur(d.getEntrees(), false, exclus);
        // BFS à l'envers : depuis où peut-on revenir aux entrées ?
        Set<Point> retour = parcoursLargeur(d.getEntrees(), true, exclus);
        for (Point p : d.getPoints()) {
            if (!atteignables.contains(p)) {
                e.inaccessibles.add(p);   // on ne peut pas y aller
            } else if (!retour.contains(p)) {
                e.pieges.add(p);          // on peut y aller mais pas en revenir
            }
        }
        // un tronçon ouvert qui part d'un point inaccessible ne peut plus être utilisé
        for (Troncon t : d.getTroncons()) {
            if (t.estOuvert() && !exclus.contains(t) && e.inaccessibles.contains(t.getOrigine())) {
                e.inutilisables.add(t);
            }
        }
        return e;
    }

    // Parcours en largeur sur les tronçons ouverts (sans tronçon exclu).
    // Entrée : sources = les points de départ
    // Entrée : inverse = true pour suivre les arcs à l'envers
    // Sortie : tous les points atteints
    public Set<Point> parcoursLargeur(Collection<Point> sources, boolean inverse) {
        return parcoursLargeur(sources, inverse, Collections.emptySet());
    }

    // Parcours en largeur (BFS) sur les tronçons ouverts, en ignorant certains tronçons.
    // Entrée : sources = les points de départ (ici les entrées du domaine)
    // Entrée : inverse = true pour remonter les arcs (on utilise les listes d'entrants au lieu des sortants)
    // Entrée : exclus = tronçons considérés comme fermés
    // Sortie : tous les points atteints
    public Set<Point> parcoursLargeur(Collection<Point> sources, boolean inverse, Set<Troncon> exclus) {
        // "vus" = les points déjà découverts, pour ne pas les traiter deux fois (sinon boucle infinie sur un cycle)
        Set<Point> vus = new HashSet<>(sources);
        // la file : on traite les points dans l'ordre où on les découvre (premier arrivé, premier servi)
        Deque<Point> file = new ArrayDeque<>(sources);
        while (!file.isEmpty()) {
            Point u = file.poll(); // on prend le premier point de la file
            // on regarde tous ses voisins grâce aux listes d'adjacence
            // en mode inverse on prend les arcs qui ARRIVENT sur u, sinon ceux qui PARTENT de u
            for (Troncon t : inverse ? u.getEntrants() : u.getSortants()) {
                if (!t.estOuvert() || exclus.contains(t)) {
                    continue; // tronçon fermé (pour de vrai ou dans la simulation) : on ne passe pas
                }
                // le voisin est à l'autre bout de l'arc
                Point v = inverse ? t.getOrigine() : t.getDestination();
                // add() renvoie true seulement si v n'avait jamais été vu
                if (vus.add(v)) {
                    file.add(v); // nouveau point découvert : on l'ajoute à la file pour explorer ses voisins
                }
            }
        }
        return vus;
    }
}
