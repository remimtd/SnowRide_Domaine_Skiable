package snowride.modele.algorithmes;

import snowride.modele.domaine.DomaineSkiable;
import snowride.modele.domaine.Point;
import snowride.modele.domaine.Remontee;
import snowride.modele.domaine.Troncon;
import snowride.modele.resultats.IndicateurSaturation;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

// Analyse de la saturation des remontées (nouveau besoin du client ajouté au livrable 3).
// Le but : repérer les remontées qui risquent d'avoir trop de monde (les goulots d'étranglement).
// On combine deux indicateurs :
// 1) La centralité (version simplifiée de la "centralité d'intermédiarité", Freeman 1977) :
// pour chaque couple de points (départ, arrivée), on calcule le plus court chemin avec Dijkstra
// et on regarde quelles remontées il utilise. Plus une remontée apparaît dans des chemins,
// plus elle est "centrale", donc plus elle va être chargée.
// Demande estimée = centralité × fréquentation du domaine (donnée dans parametres.txt).
// 2) La coupe minimale (calculée par FlotMaximal) entre la première entrée et le point le plus haut :
// ce sont les remontées qui limitent le nombre de skieurs pouvant monter au sommet.
// Complexité : on lance Dijkstra depuis chaque point, donc V fois : O(V (V + E) log V),
// plus le flot maximal (Edmonds-Karp) en O(V · E²).
// Source : cours de Théorie des graphes ING2 + Cormen et al., Introduction to Algorithms (3e éd.)
public class AnalyseSaturation {

    // Constructeur vide, il n'y a rien à initialiser.
    // Entrée : rien
    // Sortie : rien (constructeur : il crée l'objet)
    public AnalyseSaturation() {
    }

    private final Dijkstra dijkstra = new Dijkstra();
    // on garde le dernier flot calculé pour que le contrôleur puisse afficher sa valeur et la coupe
    private FlotMaximal dernierFlot;
    private double dernierFlotValeur;

    // Calcule les indicateurs de saturation de toutes les remontées.
    // Entrée : d = le domaine
    // Sortie : un indicateur par remontée
    public List<IndicateurSaturation> indicateurs(DomaineSkiable d) {
        // 1) centralité de chaque remontée
        Map<Remontee, Double> centralite = centralite(d);

        // 2) flot maximal de l'entrée vers le sommet du domaine → les remontées de la coupe minimale sont des goulots
        Set<Remontee> goulots = new HashSet<>();
        dernierFlot = null;
        if (!d.getEntrees().isEmpty()) {
            Point source = d.getEntrees().get(0);
            Point sommet = pointLePlusHaut(d);
            if (sommet != null && sommet != source) {
                dernierFlot = new FlotMaximal();
                dernierFlotValeur = dernierFlot.calculer(d, source, sommet);
                goulots.addAll(dernierFlot.getCoupeMinimale());
            }
        }

        // 3) on crée un indicateur par remontée
        int freq = d.getParametres().getFrequentation();
        List<IndicateurSaturation> res = new ArrayList<>();
        for (Remontee r : d.getRemontees()) {
            double c = centralite.getOrDefault(r, 0.0);
            // une remontée fermée n'a pas de demande
            double demande = r.estOuvert() ? c * freq : 0;
            res.add(new IndicateurSaturation(r, c, demande, goulots.contains(r)));
        }
        return res;
    }

    // Simule une nouvelle capacité pour une remontée ("et si on installait une remontée plus rapide ?").
    // Après le calcul, on remet l'ancienne capacité : le vrai domaine n'est pas modifié.
    // Entrée : d = le domaine
    // Entrée : r = la remontée à améliorer
    // Entrée : cap = la nouvelle capacité (personnes par heure)
    // Sortie : les indicateurs avec la capacité simulée
    public List<IndicateurSaturation> simulerCapacite(DomaineSkiable d, Remontee r, int cap) {
        int ancienne = r.getCapacite(); // on retient l'ancienne valeur pour la remettre après
        try {
            r.setCapacite(cap);
            List<IndicateurSaturation> res = indicateurs(d);
            // problème : un indicateur relit la capacité directement sur la remontée,
            // donc après avoir remis l'ancienne valeur il afficherait la mauvaise capacité.
            // On remplace donc la remontée simulée par une copie qui garde la nouvelle capacité.
            List<IndicateurSaturation> figes = new ArrayList<>();
            for (IndicateurSaturation i : res) {
                Remontee copie = i.getRemontee() == r ? copieAvecCapacite(r, cap) : i.getRemontee();
                figes.add(new IndicateurSaturation(copie, i.getCentralite(), i.getDebitDemande(),
                        i.estDansCoupeMinimale()));
            }
            return figes;
        } finally {
            // finally : exécuté dans tous les cas, même s'il y a une exception → la capacité est toujours remise
            r.setCapacite(ancienne);
        }
    }

    // Crée une copie de la remontée avec une autre capacité (utilisé pour la simulation).
    // Entrée : r = la remontée à copier
    // Entrée : cap = la nouvelle capacité en pers/h
    // Sortie : la copie de la remontée
    private Remontee copieAvecCapacite(Remontee r, int cap) {
        return new Remontee(r.getId(), r.getNom(), r.getOrigine(), r.getDestination(), r.getLongueur(),
                r.getType(), r.getDureeTrajet(), r.getAttenteMoyenne(), cap, r.getEtat());
    }

    // Calcule la centralité de chaque remontée : la part des trajets (plus courts chemins) qui l'utilisent.
    // Entrée : d = le domaine
    // Sortie : pour chaque remontée, un nombre entre 0 et 1 (ex. 0.25 = utilisée par 25 % des trajets)
    private Map<Remontee, Double> centralite(DomaineSkiable d) {
        // compteur du nombre de trajets qui passent par chaque remontée
        Map<Remontee, Double> compte = new LinkedHashMap<>();
        for (Remontee r : d.getRemontees()) {
            compte.put(r, 0.0);
        }
        Criteres c = new Criteres(); // critères par défaut : plus court en durée, éléments ouverts
        int couples = 0; // nombre total de trajets (départ, arrivée) possibles
        for (Point s : d.getPoints()) {
            // un seul Dijkstra depuis s donne les plus courts chemins vers TOUS les autres points
            Dijkstra.Resultat res = dijkstra.executer(s, c, false);
            for (Point t : res.getPredecesseurs().keySet()) {
                if (t == s) {
                    continue;
                }
                couples++;
                // on reconstruit le chemin de t jusqu'à s en remontant les prédécesseurs,
                // et on compte chaque remontée rencontrée
                for (Point p = t; p != s; ) {
                    Troncon tr = res.getPredecesseurs().get(p);
                    if (tr instanceof Remontee) {
                        compte.merge((Remontee) tr, 1.0, Double::sum); // +1 pour cette remontée
                    }
                    p = tr.getOrigine(); // on recule d'un tronçon
                }
            }
        }
        // on divise par le nombre de trajets pour avoir une proportion
        if (couples > 0) {
            for (Map.Entry<Remontee, Double> e : compte.entrySet()) {
                e.setValue(e.getValue() / couples);
            }
        }
        return compte;
    }

    // Renvoie le point de plus haute altitude (utilisé comme "sommet" pour le flot maximal).
    // Entrée : d = le domaine skiable
    // Sortie : le point le plus haut
    private Point pointLePlusHaut(DomaineSkiable d) {
        Point best = null;
        for (Point p : d.getPoints()) {
            if (best == null || p.getAltitude() > best.getAltitude()) {
                best = p;
            }
        }
        return best;
    }

    // Renvoie le flot maximal calculé au dernier appel de indicateurs().
    // Entrée : rien
    // Sortie : le flot maximal (null si on n'a pas pu le calculer)
    public FlotMaximal getDernierFlot() {
        return dernierFlot;
    }

    // Renvoie la valeur du dernier flot maximal calculé.
    // Entrée : rien
    // Sortie : la valeur en personnes par heure
    public double getDernierFlotValeur() {
        return dernierFlotValeur;
    }
}
