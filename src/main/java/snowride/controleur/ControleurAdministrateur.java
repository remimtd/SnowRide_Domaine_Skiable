package snowride.controleur;

import snowride.io.ChargeurDomaine;
import snowride.io.FormatFichierException;
import snowride.io.SauvegardeDomaine;
import snowride.modele.domaine.DomaineSkiable;
import snowride.vue.Vue;

import java.util.ArrayList;
import java.util.List;

// Contrôleur de l'administrateur. Il permet de :
// - charger un nouveau domaine depuis un fichier (UC5),
// - choisir le domaine actif (celui utilisé par les bornes),
// - sauvegarder l'état du domaine dans un fichier.
// Comme tous les contrôleurs, il ne fait pas d'affichage lui-même : il passe par la Vue.
// Source : cas d'utilisation (UC) de notre rapport + cours de POO Java (modèle MVC)
public class ControleurAdministrateur {
    private final Application application; // pour accéder aux domaines chargés et au domaine actif
    private final Vue vue;
    private final OutilsSaisie saisie;     // pour les saisies contrôlées (menus, etc.)

    // Crée le contrôleur.
    // Entrée : application = l'application (domaines chargés, domaine actif)
    // Entrée : vue = la vue utilisée pour dialoguer avec l'administrateur
    // Sortie : rien (constructeur : il crée l'objet)
    public ControleurAdministrateur(Application application, Vue vue) {
        this.application = application;
        this.vue = vue;
        this.saisie = new OutilsSaisie(vue);
    }

    // UC5 : charge un domaine depuis un fichier choisi par l'administrateur.
    // Entrée : rien
    // Sortie : rien
    public void chargerDomaine() {
        String chemin = vue.lireTexte("Chemin du fichier du domaine (ex : donnees/domaines/test_mini.txt) :");
        if (chemin.isEmpty()) {
            vue.afficherErreur("Aucun fichier indiqué.");
            return;
        }
        try {
            // le chargeur vérifie tout le fichier ; s'il y a un problème il lève une exception
            DomaineSkiable d = new ChargeurDomaine(application.getParametres()).charger(chemin);
            application.ajouterDomaine(d);
            vue.afficherMessage("Domaine chargé : " + d.resume());
            // si c'était le premier domaine, il devient automatiquement le domaine actif
            if (application.getDomaineActif() == d) {
                vue.afficherMessage("Il devient le domaine actif.");
            }
        } catch (FormatFichierException e) {
            // fichier faux : on affiche où est l'erreur, et rien n'est ajouté
            vue.afficherErreur(e.getMessageComplet());
            vue.afficherMessage("Chargement refusé : aucun domaine ajouté.");
        }
    }

    // Permet de choisir le domaine actif parmi ceux qui sont chargés.
    // Entrée : rien
    // Sortie : rien
    public void choisirDomaineActif() {
        List<DomaineSkiable> ds = application.getDomaines();
        if (ds.isEmpty()) {
            vue.afficherErreur("Aucun domaine chargé.");
            return;
        }
        // on prépare le texte de chaque option du menu (nom + "(actif)" + fichier d'origine)
        List<String> noms = new ArrayList<>();
        for (DomaineSkiable d : ds) {
            noms.add(d.getNom() + (d == application.getDomaineActif() ? "  (actif)" : "")
                    + (d.getFichierSource() != null ? "  - " + d.getFichierSource() : ""));
        }
        int c = saisie.choisir("Choisir le domaine actif", noms);
        // c = 0 veut dire "retour", sinon c - 1 est l'indice du domaine dans la liste
        if (c > 0) {
            application.changerDomaine(ds.get(c - 1));
            vue.afficherMessage("Domaine actif : " + ds.get(c - 1).resume());
        }
    }

    // Affiche la liste des domaines chargés (le domaine actif est marqué d'une étoile).
    // Entrée : rien
    // Sortie : rien
    public void listerDomaines() {
        if (application.getDomaines().isEmpty()) {
            vue.afficherMessage("Aucun domaine chargé.");
        }
        for (DomaineSkiable d : application.getDomaines()) {
            vue.afficherMessage((d == application.getDomaineActif() ? " * " : "   ") + d.resume());
        }
    }

    // Sauvegarde le domaine actif dans un fichier, avec l'état actuel (pistes fermées comprises).
    // Entrée : rien
    // Sortie : rien
    public void sauvegarder() {
        DomaineSkiable d = application.getDomaineActif();
        if (d == null) {
            vue.afficherErreur("Aucun domaine actif.");
            return;
        }
        // par défaut on propose de réécrire le fichier d'origine
        String defaut = d.getFichierSource() != null ? d.getFichierSource() : "domaine_sauvegarde.txt";
        String chemin = vue.lireTexte("Fichier de sauvegarde [" + defaut + "] :");
        if (chemin.isEmpty()) {
            chemin = defaut; // l'utilisateur a juste appuyé sur Entrée
        }
        try {
            new SauvegardeDomaine().sauvegarder(d, chemin);
            vue.afficherMessage("Domaine « " + d.getNom() + " » sauvegardé dans " + chemin);
        } catch (FormatFichierException e) {
            vue.afficherErreur(e.getMessageComplet());
        }
    }
}
