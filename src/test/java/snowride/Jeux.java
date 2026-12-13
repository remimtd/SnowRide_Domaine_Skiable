package snowride;

import snowride.io.ChargeurDomaine;
import snowride.io.FormatFichierException;
import snowride.modele.domaine.DomaineSkiable;
import snowride.modele.domaine.ElementDomaine;
import snowride.modele.domaine.Parametres;
import snowride.modele.domaine.Point;
import snowride.modele.domaine.Troncon;
import snowride.vue.VueConsole;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

// Jeux de données et outils communs aux tests (chemins relatifs à la racine du projet).
// Source : plan de tests de notre rapport (livrable 4) + documentation JUnit 5
public final class Jeux {
    public static final String RISOUL = "donnees/domaines/foret_blanche_risoul.txt";
    public static final String MINI = "donnees/domaines/test_mini.txt";
    public static final String MULTI = "donnees/domaines/test_multigraphe_cycle.txt";
    public static final String LIMITE = "donnees/domaines/test_cas_limite.txt";
    public static final String ERR_REF = "donnees/erreurs/test_erreur_reference.txt";
    public static final String ERR_FORMAT = "donnees/erreurs/test_erreur_format.txt";
    public static final String ERR_VIDE = "donnees/erreurs/test_vide.txt";
    public static final String ERR_SANS_ENTREE = "donnees/erreurs/test_sans_entree.txt";

    // Constructeur privé : la classe ne contient que des outils statiques.
    // Entrée : rien
    // Sortie : rien (constructeur : il crée l'objet)
    private Jeux() {
    }

    // Charge un domaine pour un test.
    // Entrée : chemin = fichier du domaine
    // Sortie : le domaine chargé (échec du test si le fichier est invalide)
    public static DomaineSkiable charger(String chemin) {
        try {
            return new ChargeurDomaine(new Parametres()).charger(chemin);
        } catch (FormatFichierException e) {
            throw new AssertionError(e.getMessageComplet(), e);
        }
    }

    // Charge le domaine principal (Risoul - La Forêt Blanche).
    // Entrée : rien
    // Sortie : le domaine Risoul - La Forêt Blanche
    public static DomaineSkiable risoul() {
        return charger(RISOUL);
    }

    // Raccourci pour récupérer un point par son identifiant.
    // Entrée : d = domaine
    // Entrée : id = identifiant du point
    // Sortie : le point
    public static Point p(DomaineSkiable d, String id) {
        return d.getPoint(id);
    }

    // Raccourci pour récupérer un tronçon par son identifiant.
    // Entrée : d = domaine
    // Entrée : id = identifiant d'une piste ou remontée
    // Sortie : le tronçon
    public static Troncon t(DomaineSkiable d, String id) {
        return (Troncon) d.getElement(id);
    }

    // Ferme plusieurs éléments d'un coup.
    // Entrée : d = domaine
    // Entrée : ids = identifiants des éléments à fermer
    // Sortie : rien
    public static void fermer(DomaineSkiable d, String... ids) {
        for (String id : ids) {
            ElementDomaine e = d.getElement(id);
            e.fermer();
        }
    }

    // Vue console alimentée par un script de saisies, dont on récupère la sortie.
    public static final class VueScript {
        private final ByteArrayOutputStream sortie = new ByteArrayOutputStream();
        public final VueConsole vue;

        // Crée une vue console qui lit les saisies données au lieu du clavier.
        // Entrée : saisies = lignes saisies successivement
        // Sortie : rien (constructeur : il crée l'objet)
        public VueScript(String... saisies) {
            String in = String.join("\n", saisies) + "\n";
            vue = new VueConsole(new ByteArrayInputStream(in.getBytes(StandardCharsets.UTF_8)),
                    new PrintStream(sortie, true, StandardCharsets.UTF_8));
        }

        // Récupère tout ce que la console a affiché (pour le vérifier dans le test).
        // Entrée : rien
        // Sortie : tout ce qui a été affiché
        public String sortie() {
            return sortie.toString(StandardCharsets.UTF_8);
        }
    }
}
