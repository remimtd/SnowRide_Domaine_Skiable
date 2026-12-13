package snowride.app;

import snowride.app.ui.Theme;
import snowride.controleur.Application;
import snowride.modele.domaine.ElementDomaine;
import snowride.modele.resultats.CircuitDamage;
import snowride.modele.resultats.IndicateurSaturation;
import snowride.modele.resultats.ResultatAccessibilite;
import snowride.modele.resultats.Trajet;
import snowride.vue.Vue;

import javax.swing.SwingUtilities;
import java.util.ArrayList;
import java.util.List;

// Point d'entrée de l'application graphique SnowRide.
// Elle réutilise exactement le même modèle, les mêmes algorithmes et les mêmes fichiers
// que la version console : Application charge les données, seule la vue change.
// C'est l'objectif du pattern MVC demandé par le sujet.
// Lancement : java -cp ... snowride.app.SnowRideApp [dossierDonnees].
// Source : interface générée avec l'aide de l'IA Claude (Anthropic), à partir de la documentation Java Swing (Oracle)
public final class SnowRideApp {

    private static final List<String> JOURNAL = new ArrayList<>();

    // Constructeur privé : cette classe sert juste à lancer le programme, on ne crée pas d'objet.
    // Entrée : rien
    // Sortie : rien (constructeur : il crée l'objet)
    private SnowRideApp() {
    }

    // Lance l'application.
    // Entrée : args = args[0] facultatif : dossier des données (par défaut « donnees »)
    // Sortie : rien
    public static void main(String[] args) {
        System.setProperty("awt.useSystemAAFontSettings", "on");
        System.setProperty("sun.java2d.uiScale.enabled", "true");
        String dossier = args.length > 0 ? args[0] : "donnees";
        Application app = new Application(new Journal());
        app.initialiser(dossier);
        SwingUtilities.invokeLater(() -> {
            Theme.installer();
            new FenetreApp(app).setVisible(true);
        });
    }

    // Renvoie les messages du chargement initial (affichés dans le journal d'administration).
    // Entrée : rien
    // Sortie : les messages
    public static List<String> journalDemarrage() {
        return new ArrayList<>(JOURNAL);
    }

    // Vue minimale qui mémorise les messages du chargement initial.
    private static final class Journal implements Vue {
        // Affiche un message d'information.
        // Entrée : msg = le message
        // Sortie : rien
        @Override
        public void afficherMessage(String msg) {
            JOURNAL.add(msg.trim());
        }

        // Affiche un message d'erreur.
        // Entrée : msg = le message
        // Sortie : rien
        @Override
        public void afficherErreur(String msg) {
            JOURNAL.add("[ERREUR] " + msg);
        }

        // Affiche un menu avec des options numérotées à partir de 1 (le 0 sert toujours à revenir en arrière).
        // Entrée : titre = titre du menu
        // Entrée : options = texte de chaque option
        // Sortie : rien
        @Override
        public void afficherMenu(String titre, List<String> options) {
            throw new UnsupportedOperationException();
        }

        // Lit un nombre entier tapé par l'utilisateur.
        // L'implémentation doit redemander tant que ce n'est pas un nombre.
        // Entrée : rien
        // Sortie : le nombre saisi
        @Override
        public int lireChoix() {
            throw new UnsupportedOperationException();
        }

        // Pose une question et renvoie la réponse de l'utilisateur.
        // Entrée : question = la question à afficher
        // Sortie : la réponse (peut être vide si l'utilisateur appuie juste sur Entrée)
        @Override
        public String lireTexte(String question) {
            throw new UnsupportedOperationException();
        }

        // Affiche un trajet : les étapes, la durée et la distance totales (UC1 et UC2).
        // Entrée : t = le trajet à afficher
        // Sortie : rien
        @Override
        public void afficherTrajet(Trajet t) {
            JOURNAL.add(t.toString());
        }

        // Affiche le résultat d'une analyse d'accessibilité : points inaccessibles, zones touchées... (UC4).
        // Entrée : r = le résultat de l'analyse
        // Sortie : rien
        @Override
        public void afficherAccessibilite(ResultatAccessibilite r) {
        }

        // Affiche les indicateurs de saturation des remontées (extension).
        // Entrée : l = la liste des indicateurs, un par remontée
        // Sortie : rien
        @Override
        public void afficherIndicateurs(List<IndicateurSaturation> l) {
        }

        // Affiche une liste d'éléments du domaine (pistes, remontées ou services) sous forme de tableau (UC6).
        // "? extends ElementDomaine" permet de passer une List de Piste, de Remontee, etc.
        // Entrée : titre = titre de la liste
        // Entrée : elements = les éléments à afficher
        // Sortie : rien
        @Override
        public void afficherElements(String titre, List<? extends ElementDomaine> elements) {
        }

        // Affiche la tournée de damage (extension).
        // Entrée : c = le circuit calculé
        // Sortie : rien
        @Override
        public void afficherCircuitDamage(CircuitDamage c) {
        }
    }
}
