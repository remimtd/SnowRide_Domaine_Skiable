package snowride.modele.algorithmes;

import snowride.modele.domaine.DomaineSkiable;
import snowride.modele.domaine.Point;
import snowride.modele.domaine.Troncon;
import snowride.modele.enums.CritereOptimisation;
import snowride.modele.resultats.Trajet;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

// Recherche d'un parcours de glisse (UC2), avec ou sans retour au point de départ.
// Algorithme : parcours en profondeur (DFS) récursif avec retour arrière (backtracking) et élagage.
// Sources : cours de Théorie des graphes ING2 (parcours en profondeur) ;
// Cormen et al., Introduction to Algorithms, ch. 22 (DFS).
// Principe :
// - depuis le départ, on essaie un par un chaque tronçon autorisé pas encore utilisé dans le chemin ;
// - on avance récursivement, puis on revient en arrière pour essayer les autres possibilités ;
// - on abandonne une branche dès que la durée dépasse la durée maximale.
// Un chemin est une solution si :
// - avec retour : il revient au départ et contient au moins nbMin descentes ;
// - sans retour : il finit par une descente et contient au moins nbMin descentes.
// Chaque tronçon n'est utilisé qu'une fois par parcours, sinon on pourrait tourner en rond
// à l'infini : c'est ce qui garantit que l'algorithme se termine.
// Le meilleur parcours est celui qui minimise le critère choisi (la durée par défaut), comme dans le test TA-03.
// Élagage (avec retour) : on calcule une seule fois, avec un Dijkstra inverse, le temps minimal
// pour revenir au départ depuis chaque point. Si durée actuelle + temps minimal de retour > durée max,
// ça ne sert à rien de continuer cette branche.
// Complexité : exponentielle dans le pire cas (on teste beaucoup de chemins), mais limitée en pratique
// par la durée max, l'élagage et limiteNoeuds. Mémoire : O(profondeur du chemin).
public class RechercheParcours {

    // Constructeur vide, il n'y a rien à initialiser.
    // Entrée : rien
    // Sortie : rien (constructeur : il crée l'objet)
    public RechercheParcours() {
    }

    // Durée maximale utilisée si l'usager n'en donne pas (1 h).
    public static final int DUREE_MAX_DEFAUT = 3600;
    // Nombre maximal de solutions gardées pour l'affichage.
    public static final int MAX_SOLUTIONS = 20;

    private final Dijkstra dijkstra = new Dijkstra();

    private Trajet meilleur;
    // garde-fou : on arrête la recherche après ce nombre d'appels récursifs (évite que ça tourne trop longtemps)
    private int limiteNoeuds = 500_000;

    // état de la recherche en cours (en attributs pour ne pas les passer à chaque appel récursif)
    private Point depart;
    private Criteres criteres;
    private boolean retour;
    private int nbMin;
    private double dureeMax;
    private Map<Point, Double> dureeRetour; // temps minimal pour revenir au départ depuis chaque point
    private int noeudsExplores;
    private final List<Trajet> solutions = new ArrayList<>();

    // Cherche le meilleur parcours.
    // Entrée : d = le domaine
    // Entrée : dep = le point de départ
    // Entrée : c = les critères (filtres, critère à optimiser, durée max)
    // Entrée : retour = true pour revenir au point de départ
    // Entrée : nbMin = le nombre minimal de descentes (au moins 1)
    // Sortie : le meilleur parcours, ou vide si aucun ne respecte les contraintes
    public Optional<Trajet> chercher(DomaineSkiable d, Point dep, Criteres c, boolean retour, int nbMin) {
        // on remet tout à zéro pour cette nouvelle recherche
        this.depart = dep;
        this.criteres = c;
        this.retour = retour;
        this.nbMin = Math.max(1, nbMin); // au moins 1 descente, sinon ce n'est pas un parcours de glisse
        this.dureeMax = c.getDureeMax() != null ? c.getDureeMax() : DUREE_MAX_DEFAUT;
        this.meilleur = null;
        this.noeudsExplores = 0;
        this.solutions.clear();
        if (dep == null || dureeMax <= 0) {
            return Optional.empty();
        }
        if (retour) {
            // Dijkstra inverse (vers le départ), toujours sur la durée, pour l'élagage
            Criteres retourDuree = new Criteres(c).setAOptimiser(CritereOptimisation.DUREE);
            dureeRetour = dijkstra.distancesVers(d, dep, retourDuree);
        }
        explorer(dep, 0, new ArrayList<>(), new HashSet<>());
        // on trie les solutions de la meilleure à la moins bonne et on n'en garde que MAX_SOLUTIONS
        solutions.sort(comparateur());
        while (solutions.size() > MAX_SOLUTIONS) {
            solutions.remove(solutions.size() - 1);
        }
        return Optional.ofNullable(meilleur);
    }

    // Si aucun parcours ne respecte la durée max, cherche le parcours le plus proche :
    // on relance la recherche avec une durée max de 4 h (cas alternatif de UC2).
    // Entrée : d = le domaine
    // Entrée : dep = le point de départ
    // Entrée : c = les critères
    // Entrée : retour = true pour revenir au point de départ
    // Entrée : nbMin = le nombre minimal de descentes
    // Sortie : le parcours le plus proche, ou vide
    public Optional<Trajet> chercherPlusProche(DomaineSkiable d, Point dep, Criteres c, boolean retour, int nbMin) {
        Criteres relache = new Criteres(c).setDureeMax(4 * 3600);
        return chercher(d, dep, relache, retour, nbMin);
    }

    // Le DFS récursif avec retour arrière.
    // Entrée : p = le point où on est
    // Entrée : duree = la durée totale du chemin actuel
    // Entrée : chemin = les tronçons du chemin actuel
    // Entrée : utilises = les tronçons déjà utilisés dans le chemin actuel
    // Sortie : rien
    private void explorer(Point p, double duree, List<Troncon> chemin, Set<Troncon> utilises) {
        // garde-fou : trop d'appels, on arrête
        if (++noeudsExplores > limiteNoeuds) {
            return;
        }
        // le chemin actuel est peut-être une solution : on l'enregistre (mais on continue à chercher plus loin)
        if (!chemin.isEmpty() && estSolution(p, chemin)) {
            enregistrer(new Trajet(depart, chemin));
        }
        for (Troncon t : p.getSortants()) {
            // on saute les tronçons déjà pris ou interdits par les critères (fermé, niveau trop dur...)
            if (utilises.contains(t) || !t.estAutorise(criteres)) {
                continue;
            }
            double nd = duree + t.getDuree();
            // trop long : on ne va pas plus loin par là (le 1e-9 évite les erreurs d'arrondi des double)
            if (nd > dureeMax + 1e-9) {
                continue;
            }
            if (retour) {
                Double r = dureeRetour.get(t.getDestination());
                // null = on ne peut pas revenir au départ depuis là
                if (r == null || nd + r > dureeMax + 1e-9) {
                    continue; // impossible de revenir à temps : élagage
                }
            }
            // on avance sur le tronçon...
            chemin.add(t);
            utilises.add(t);
            explorer(t.getDestination(), nd, chemin, utilises);
            // ...puis on revient en arrière pour tester les autres tronçons (backtracking)
            chemin.remove(chemin.size() - 1);
            utilises.remove(t);
        }
    }

    // Vérifie si le chemin actuel respecte les conditions d'une solution.
    // Entrée : p = un point du domaine
    // Entrée : chemin = les tronçons du chemin actuel
    // Sortie : true si le chemin est une solution
    private boolean estSolution(Point p, List<Troncon> chemin) {
        // on compte les descentes (les pistes) du chemin
        int descentes = 0;
        for (Troncon t : chemin) {
            if (t.estDescente()) {
                descentes++;
            }
        }
        if (descentes < nbMin) {
            return false;
        }
        if (retour) {
            return p == depart; // il faut être revenu au départ
        }
        // sans retour : il faut finir par une descente (pas par une remontée)
        return chemin.get(chemin.size() - 1).estDescente();
    }

    // Ajoute une solution et met à jour le meilleur parcours si besoin.
    // Entrée : t = le trajet
    // Sortie : rien
    private void enregistrer(Trajet t) {
        solutions.add(t);
        if (meilleur == null || comparateur().compare(t, meilleur) < 0) {
            meilleur = t;
        }
        // pour ne pas remplir la mémoire : de temps en temps on trie et on ne garde que les meilleures
        if (solutions.size() > 10 * MAX_SOLUTIONS) {
            solutions.sort(comparateur());
            solutions.subList(MAX_SOLUTIONS, solutions.size()).clear();
        }
    }

    // Comment on compare deux parcours : d'abord le critère choisi, puis la durée,
    // puis le nombre de tronçons (pour départager les égalités).
    // Entrée : rien
    // Sortie : le comparateur de parcours
    private Comparator<Trajet> comparateur() {
        CritereOptimisation crit = criteres.getAOptimiser();
        return Comparator.<Trajet>comparingDouble(t -> cout(t, crit))
                .thenComparingDouble(Trajet::getDureeTotale)
                .thenComparingInt(t -> t.getEtapes().size());
    }

    // Coût total d'un parcours pour le critère choisi (somme des poids des tronçons).
    // Entrée : t = le trajet
    // Entrée : crit = le critère choisi
    // Sortie : le coût total du parcours
    private static double cout(Trajet t, CritereOptimisation crit) {
        double s = 0;
        for (Troncon tr : t.getEtapes()) {
            s += tr.getPoids(crit); // polymorphisme : Piste et Remontee calculent leur poids chacune à leur façon
        }
        return s;
    }

    // Renvoie les solutions de la dernière recherche, de la meilleure à la moins bonne.
    // Entrée : rien
    // Sortie : une copie de la liste des solutions
    public List<Trajet> getSolutions() {
        return new ArrayList<>(solutions); // copie : on ne veut pas qu'on modifie notre liste de l'extérieur
    }

    // Renvoie le meilleur parcours de la dernière recherche.
    // Entrée : rien
    // Sortie : le meilleur parcours (null si aucun)
    public Trajet getMeilleur() {
        return meilleur;
    }

    // Renvoie la limite de nœuds explorés.
    // Entrée : rien
    // Sortie : la limite d'appels récursifs
    public int getLimiteNoeuds() {
        return limiteNoeuds;
    }

    // Change le nombre maximal d'appels récursifs (garde-fou).
    // Entrée : limiteNoeuds = la nouvelle limite
    // Sortie : rien
    public void setLimiteNoeuds(int limiteNoeuds) {
        this.limiteNoeuds = limiteNoeuds;
    }

    // Indique si la dernière recherche a été arrêtée par la limite de nœuds.
    // Entrée : rien
    // Sortie : true si la recherche a été interrompue
    public boolean limiteAtteinte() {
        return noeudsExplores > limiteNoeuds;
    }
}
