package snowride.modele.resultats;

import snowride.modele.domaine.Point;
import snowride.modele.domaine.Troncon;
import snowride.modele.domaine.Zone;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

// Résultat d'une analyse d'accessibilité (UC4 : impact d'une fermeture).
// - inaccessibles : points qu'on ne peut plus atteindre depuis les entrées ;
// - pièges : points atteignables d'où l'on ne peut plus revenir à une entrée ;
// - zonesTouchees : zones contenant au moins un point impacté ;
// - inutilisables : tronçons ouverts devenus inutilisables (origine inaccessible).
// Source : diagramme de classes de notre rapport + cours de POO Java (héritage, encapsulation)
public class ResultatAccessibilite {
    private final Set<Point> inaccessibles = new LinkedHashSet<>();
    private final Set<Point> pieges = new LinkedHashSet<>();
    private final Set<Zone> zonesTouchees = new LinkedHashSet<>();
    private final List<Troncon> inutilisables = new ArrayList<>();
    private final List<Troncon> fermeturesSimulees = new ArrayList<>();

    // Crée un objet ResultatAccessibilite.
    // Entrée : inaccessibles = points inaccessibles
    // Entrée : pieges = points pièges
    // Entrée : inutilisables = tronçons devenus inutilisables
    // Entrée : fermeturesSimulees = tronçons dont la fermeture a été simulée (vide = état réel)
    // Sortie : rien (constructeur : il crée l'objet)
    public ResultatAccessibilite(Set<Point> inaccessibles, Set<Point> pieges,
                                 List<Troncon> inutilisables, List<Troncon> fermeturesSimulees) {
        this.inaccessibles.addAll(inaccessibles);
        this.pieges.addAll(pieges);
        this.inutilisables.addAll(inutilisables);
        this.fermeturesSimulees.addAll(fermeturesSimulees);
        for (Point p : inaccessibles) {
            if (p.getZone() != null) {
                zonesTouchees.add(p.getZone());
            }
        }
        for (Point p : pieges) {
            if (p.getZone() != null) {
                zonesTouchees.add(p.getZone());
            }
        }
    }

    // Renvoie les points inaccessibles depuis les entrées.
    // Entrée : rien
    // Sortie : les points inaccessibles depuis les entrées
    public Set<Point> getInaccessibles() {
        return Collections.unmodifiableSet(inaccessibles);
    }

    // Renvoie les points d'où l'on ne peut plus revenir à une entrée.
    // Entrée : rien
    // Sortie : les points d'où l'on ne peut plus revenir à une entrée
    public Set<Point> getPieges() {
        return Collections.unmodifiableSet(pieges);
    }

    // Renvoie les zones touchées.
    // Entrée : rien
    // Sortie : les zones touchées
    public Set<Zone> getZonesTouchees() {
        return Collections.unmodifiableSet(zonesTouchees);
    }

    // Renvoie les tronçons devenus inutilisables.
    // Entrée : rien
    // Sortie : les tronçons devenus inutilisables
    public List<Troncon> getInutilisables() {
        return Collections.unmodifiableList(inutilisables);
    }

    // Renvoie les tronçons dont la fermeture a été simulée.
    // Entrée : rien
    // Sortie : les tronçons dont la fermeture a été simulée
    public List<Troncon> getFermeturesSimulees() {
        return Collections.unmodifiableList(fermeturesSimulees);
    }

    // Renvoie true si au moins un point est inaccessible ou piège.
    // Entrée : rien
    // Sortie : true si au moins un point est inaccessible ou piège
    public boolean aUnImpact() {
        return !inaccessibles.isEmpty() || !pieges.isEmpty();
    }
}
