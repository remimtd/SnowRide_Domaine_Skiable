package snowride.vue;

import snowride.modele.domaine.ElementDomaine;
import snowride.modele.domaine.Piste;
import snowride.modele.domaine.Point;
import snowride.modele.domaine.Remontee;
import snowride.modele.domaine.Service;
import snowride.modele.domaine.Troncon;
import snowride.modele.resultats.CircuitDamage;
import snowride.modele.resultats.IndicateurSaturation;
import snowride.modele.resultats.ResultatAccessibilite;
import snowride.modele.resultats.Trajet;

import java.io.InputStream;
import java.io.PrintStream;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Scanner;

// La vue en mode console : c'est la seule classe qui affiche du texte et lit le clavier.
// Elle implémente l'interface Vue, donc les contrôleurs ne savent même pas qu'ils parlent à une console.
// Toute la mise en forme (tableaux, durées en minutes...) est faite ici et pas dans le modèle.
// Source : cas d'utilisation (UC) de notre rapport + cours de POO Java (modèle MVC)
public class VueConsole implements Vue {
    private final Scanner scanner; // pour lire ce que tape l'utilisateur
    private final PrintStream out;  // là où on écrit (la console en temps normal)

    // Crée une vue qui lit le clavier et écrit dans la console (utilisation normale).
    // Entrée : rien
    // Sortie : rien (constructeur : il crée l'objet)
    public VueConsole() {
        // appelle l'autre constructeur avec l'entrée et la sortie standard
        this(System.in, System.out);
    }

    // Crée une vue sur des flux choisis.
    // Sert pour les tests : on peut simuler ce que tape l'utilisateur et récupérer ce qui est affiché.
    // Entrée : in = flux d'entrée (ce qui est "tapé")
    // Entrée : out = flux de sortie (ce qui est affiché)
    // Sortie : rien (constructeur : il crée l'objet)
    public VueConsole(InputStream in, PrintStream out) {
        this.scanner = new Scanner(in, "UTF-8");
        this.out = out;
    }

    // Affiche un menu avec des options numérotées à partir de 1 (le 0 sert toujours à revenir en arrière).
    // Entrée : titre = titre du menu
    // Entrée : options = texte de chaque option
    // Sortie : rien
    @Override
    public void afficherMenu(String titre, List<String> options) {
        out.println();
        out.println("=== " + titre + " ===");
        // les options sont numérotées à partir de 1, le 0 est toujours "Retour"
        for (int i = 0; i < options.size(); i++) {
            out.printf("  %2d. %s%n", i + 1, options.get(i));
        }
        out.println("   0. Retour / Quitter");
    }

    // Lit un nombre entier tapé par l'utilisateur.
    // L'implémentation doit redemander tant que ce n'est pas un nombre.
    // Entrée : rien
    // Sortie : le nombre saisi
    @Override
    public int lireChoix() {
        // on redemande tant que l'utilisateur ne tape pas un nombre
        while (true) {
            String s = lireLigne("Votre choix : ");
            if (s.isEmpty()) {
                continue; // juste Entrée : on redemande
            }
            try {
                return Integer.parseInt(s);
            } catch (NumberFormatException e) {
                afficherErreur("« " + s + " » n'est pas un nombre, recommencez.");
            }
        }
    }

    // Pose une question et renvoie la réponse de l'utilisateur.
    // Entrée : question = la question à afficher
    // Sortie : la réponse (peut être vide si l'utilisateur appuie juste sur Entrée)
    @Override
    public String lireTexte(String question) {
        return lireLigne(question + " ");
    }

    // Affiche une invite puis lit une ligne au clavier.
    // Entrée : invite = le texte affiché avant la saisie
    // Sortie : la ligne tapée par l'utilisateur
    private String lireLigne(String invite) {
        out.print(invite);
        out.flush(); // force l'affichage de l'invite avant d'attendre la saisie
        try {
            return scanner.nextLine().trim();
        } catch (NoSuchElementException | IllegalStateException e) {
            // il n'y a plus rien à lire (Ctrl+D, fin d'un fichier de test) :
            // on lance notre exception pour que le main quitte proprement au lieu de boucler à l'infini
            out.println();
            throw new FinSaisieException();
        }
    }

    // Affiche un trajet : les étapes, la durée et la distance totales (UC1 et UC2).
    // Entrée : t = le trajet à afficher
    // Sortie : rien
    @Override
    public void afficherTrajet(Trajet t) {
        out.println();
        String type = t.estBoucle() ? "Parcours en boucle" : "Trajet";
        out.println(type + " : " + t.getDepart() + " → " + t.getArrivee());
        if (t.getEtapes().isEmpty()) {
            out.println("  Vous êtes déjà à destination (trajet vide).");
        }
        // une ligne par étape ; printf permet d'aligner les colonnes (%-30s = texte sur 30 caractères)
        int i = 1;
        for (Troncon tr : t.getEtapes()) {
            out.printf("  %2d. %-30s %-6s → %-6s %6.0f m  %s%n", i++, decrire(tr),
                    tr.getOrigine().getId(), tr.getDestination().getId(), tr.getLongueur(), duree(tr.getDuree()));
        }
        out.printf("  Total : %s | %.0f m | %d descente(s), %d remontée(s)%n",
                duree(t.getDureeTotale()), t.getDistanceTotale(), t.getNbDescentes(), t.getNbRemontees());
    }

    // Petite description d'un tronçon, ex. "[BLEUE] PI2 La Forêt" ou "[TELESIEGE] R1 ...".
    // Entrée : t = un tronçon (piste ou remontée)
    // Sortie : la description du tronçon
    private String decrire(Troncon t) {
        if (t instanceof Piste) {
            Piste p = (Piste) t;
            return "[" + p.getNiveau() + "] " + p.getId() + " " + p.getNom();
        }
        Remontee r = (Remontee) t;
        return "[" + r.getType() + "] " + r.getId() + " " + r.getNom();
    }

    // Affiche le résultat d'une analyse d'accessibilité : points inaccessibles, zones touchées... (UC4).
    // Entrée : r = le résultat de l'analyse
    // Sortie : rien
    @Override
    public void afficherAccessibilite(ResultatAccessibilite r) {
        out.println();
        // si c'est une simulation, on rappelle ce qu'on a "fermé" et que rien n'a vraiment changé
        if (!r.getFermeturesSimulees().isEmpty()) {
            List<String> ids = new ArrayList<>();
            for (Troncon t : r.getFermeturesSimulees()) {
                ids.add(t.getId());
            }
            out.println("Simulation de fermeture de : " + String.join(", ", ids) + " (état réel inchangé)");
        }
        if (!r.aUnImpact()) {
            out.println("  Aucun impact : tous les points restent accessibles depuis les entrées "
                    + "et permettent d'y revenir.");
            return;
        }
        // points qu'on ne peut plus atteindre depuis les entrées
        if (!r.getInaccessibles().isEmpty()) {
            out.println("  Points inaccessibles depuis les entrées : " + points(r.getInaccessibles()));
        }
        // points "pièges" : on peut y aller mais pas en revenir
        if (!r.getPieges().isEmpty()) {
            out.println("  Points d'où l'on ne peut plus revenir à une entrée : " + points(r.getPieges()));
        }
        out.println("  Zones touchées : " + r.getZonesTouchees());
        if (!r.getInutilisables().isEmpty()) {
            List<String> ids = new ArrayList<>();
            for (Troncon t : r.getInutilisables()) {
                ids.add(t.getId());
            }
            out.println("  Éléments devenus inutilisables : " + String.join(", ", ids));
        }
    }

    // Transforme une liste de points en texte, séparés par des virgules.
    // Entrée : ps = les points
    // Sortie : le texte, ex. "P4, P5, P6"
    private String points(Iterable<Point> ps) {
        List<String> l = new ArrayList<>();
        for (Point p : ps) {
            l.add(p.toString());
        }
        return String.join(", ", l);
    }

    // Affiche les indicateurs de saturation des remontées (extension).
    // Entrée : l = la liste des indicateurs, un par remontée
    // Sortie : rien
    @Override
    public void afficherIndicateurs(List<IndicateurSaturation> l) {
        out.println();
        // ligne d'en-tête du tableau
        out.printf("  %-5s %-22s %-12s %10s %11s %9s %10s  %s%n", "Id", "Nom", "Type", "Capacité",
                "Centralité", "Demande", "Taux", "Diagnostic");
        for (IndicateurSaturation i : l) {
            Remontee r = i.getRemontee();
            // le diagnostic peut cumuler "SATURÉE" et "GOULOT"
            String diag = (i.estSaturee() ? "SATURÉE " : "") + (i.estDansCoupeMinimale() ? "GOULOT (coupe min.)" : "");
            if (!r.estOuvert()) {
                diag = "fermée";
            }
            // %% sert à afficher le caractère % dans un printf
            out.printf("  %-5s %-22s %-12s %8d/h %10.1f%% %7.0f/h %9.1f%%  %s%n", r.getId(), tronquer(r.getNom(), 22),
                    r.getType(), i.getCapacite(), 100 * i.getCentralite(), i.getDebitDemande(),
                    100 * i.getTauxSaturation(), diag.isEmpty() ? "OK" : diag);
        }
    }

    // Affiche une liste d'éléments du domaine (pistes, remontées ou services) sous forme de tableau (UC6).
    // "? extends ElementDomaine" permet de passer une List de Piste, de Remontee, etc.
    // Entrée : titre = titre de la liste
    // Entrée : elements = les éléments à afficher
    // Sortie : rien
    @Override
    public void afficherElements(String titre, List<? extends ElementDomaine> elements) {
        out.println();
        out.println("--- " + titre + " (" + elements.size() + ") ---");
        // l'affichage n'est pas le même selon le type d'élément (piste, remontée ou service)
        for (ElementDomaine e : elements) {
            if (e instanceof Piste) {
                Piste p = (Piste) e;
                out.printf("  %-5s %-24s %-6s %-9s %-4s→%-4s %6.0f m  %-11s %s%n", p.getId(), tronquer(p.getNom(), 24),
                        p.getNiveau(), p.getType(), p.getOrigine().getId(), p.getDestination().getId(),
                        p.getLongueur(), duree(p.getDuree()), p.getEtat());
            } else if (e instanceof Remontee) {
                Remontee r = (Remontee) e;
                out.printf("  %-5s %-24s %-12s %-4s→%-4s %6.0f m  %-11s %5d p/h  %s%n", r.getId(),
                        tronquer(r.getNom(), 24), r.getType(), r.getOrigine().getId(), r.getDestination().getId(),
                        r.getLongueur(), duree(r.getDuree()), r.getCapacite(), r.getEtat());
            } else if (e instanceof Service) {
                Service s = (Service) e;
                out.printf("  %-5s %-24s %-15s %-22s %s%n", s.getId(), tronquer(s.getNom(), 24), s.getType(),
                        s.getPoint(), s.getEtat());
            }
        }
    }

    // Affiche la tournée de damage (extension).
    // Entrée : c = le circuit calculé
    // Sortie : rien
    @Override
    public void afficherCircuitDamage(CircuitDamage c) {
        out.println();
        // l'ordre dans lequel les pistes sont damées
        List<String> ordre = new ArrayList<>();
        for (Piste p : c.getOrdre()) {
            ordre.add(p.getId());
        }
        out.println("Tournée de damage depuis " + c.getGarage());
        out.println("  Ordre de damage : " + String.join(" → ", ordre));
        // le chemin complet, avec les déplacements entre les pistes
        StringBuilder sb = new StringBuilder();
        for (Troncon t : c.getEtapes()) {
            sb.append(sb.length() == 0 ? "" : " → ").append(t.getId());
        }
        out.println("  Circuit complet  : " + (sb.length() == 0 ? "(vide)" : sb));
        out.printf("  Total : %s | %.0f m%n", duree(c.getDureeTotale()), c.getDistanceTotale());
    }

    // Affiche un message d'information.
    // Entrée : msg = le message
    // Sortie : rien
    @Override
    public void afficherMessage(String msg) {
        out.println(msg);
    }

    // Affiche un message d'erreur.
    // Entrée : msg = le message
    // Sortie : rien
    @Override
    public void afficherErreur(String msg) {
        // préfixe pour bien repérer les erreurs dans la console
        out.println("[ERREUR] " + msg);
    }

    // Transforme une durée en secondes en texte lisible, ex. 432 → « 7 min 12 s (432 s) ».
    // On garde aussi les secondes entre parenthèses pour comparer facilement avec les calculs à la main.
    // Entrée : secondes = la durée en secondes
    // Sortie : la durée formatée
    public static String duree(double secondes) {
        long s = Math.round(secondes);
        if (s < 60) {
            return s + " s";
        }
        // s / 60 = minutes (division entière), s % 60 = secondes restantes
        return (s / 60) + " min " + (s % 60 > 0 ? (s % 60) + " s " : "") + "(" + s + " s)";
    }

    // Coupe un texte trop long pour ne pas décaler les colonnes du tableau.
    // Entrée : s = le texte
    // Entrée : n = la longueur maximale
    // Sortie : le texte, coupé si besoin
    private static String tronquer(String s, int n) {
        return s.length() <= n ? s : s.substring(0, n - 1) + "…";
    }
}
