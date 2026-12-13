package snowride.controleur;

import snowride.modele.domaine.Borne;
import snowride.modele.domaine.DomaineSkiable;
import snowride.modele.utilisateurs.Administrateur;
import snowride.modele.utilisateurs.Gestionnaire;
import snowride.modele.utilisateurs.Utilisateur;
import snowride.vue.Vue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

// Une session = un utilisateur connecté sur un poste
// (une borne pour un usager, ou le poste du gestionnaire / de l'administrateur).
// La session affiche le bon menu selon le rôle et appelle le bon contrôleur.
// Simulation multi-utilisateurs : toutes les sessions utilisent le même objet DomaineSkiable.
// Donc si le gestionnaire ferme une piste, la prochaine recherche sur n'importe quelle borne
// en tient compte tout de suite.
// Source : cas d'utilisation (UC) de notre rapport + cours de POO Java (modèle MVC)
public class Session {
    private final Borne borne;            // null si c'est un poste du personnel
    private Utilisateur utilisateur;
    private final Vue vue;
    private final Application application; // pour récupérer le domaine actif
    private boolean active;                // passe à false quand on se déconnecte

    // Crée une session.
    // Entrée : borne = la borne utilisée (null pour un poste du personnel)
    // Entrée : utilisateur = l'utilisateur connecté
    // Entrée : vue = la vue
    // Entrée : application = l'application (pour avoir le domaine actif)
    // Sortie : rien (constructeur : il crée l'objet)
    public Session(Borne borne, Utilisateur utilisateur, Vue vue, Application application) {
        this.borne = borne;
        this.utilisateur = utilisateur;
        this.vue = vue;
        this.application = application;
    }

    // Démarre la session : on affiche le menu en boucle jusqu'à la déconnexion.
    // Entrée : rien
    // Sortie : rien
    public void demarrer() {
        active = true;
        vue.afficherMessage("Session ouverte : " + utilisateur + (borne != null ? " sur " + borne : ""));
        while (active) {
            afficherMenuPrincipal();
        }
    }

    // Affiche le menu qui correspond au rôle de l'utilisateur et exécute son choix.
    // Entrée : rien
    // Sortie : rien
    public void afficherMenuPrincipal() {
        // l'admin n'a pas besoin d'un domaine actif (c'est lui qui en charge un)
        if (utilisateur instanceof Administrateur) {
            menuAdministrateur();
            return;
        }
        // on récupère le domaine actif à chaque tour, au cas où l'admin l'aurait changé entre-temps
        DomaineSkiable d = application.getDomaineActif();
        if (d == null) {
            vue.afficherErreur("Aucun domaine actif : contactez l'administrateur.");
            deconnecter();
            return;
        }
        // instanceof pour savoir quel type d'utilisateur est connecté
        if (utilisateur instanceof Gestionnaire) {
            menuGestionnaire(new ControleurGestionnaire(d, vue));
        } else {
            // usager : le point de la borne sert de départ par défaut
            menuUsager(new ControleurUsager(d, vue, borne != null ? borne.getPoint() : null));
        }
    }

    // les options de l'usager, réutilisées au début du menu du gestionnaire
    private static final List<String> OPTIONS_USAGER = Arrays.asList(
            "Consulter les pistes et remontées",
            "Consulter les services",
            "Rechercher un itinéraire",
            "Rechercher un parcours de glisse");

    // Menu d'une borne usager.
    // Entrée : c = le contrôleur usager
    // Sortie : rien
    private void menuUsager(ControleurUsager c) {
        int choix = new OutilsSaisie(vue).choisir(titre("Borne"), OPTIONS_USAGER);
        // 0 = retour : on quitte la borne
        if (!executerUsager(c, choix)) {
            deconnecter();
        }
    }

    // Exécute un choix du menu usager (choix 1 à 4).
    // Renvoie false si le choix n'est pas une option usager (0 = retour).
    // Elle sert aussi pour le gestionnaire, qui a les mêmes options au début de son menu.
    // Entrée : c = le contrôleur usager
    // Entrée : choix = le numéro choisi dans le menu
    // Sortie : true si le choix a été traité, false sinon
    private boolean executerUsager(ControleurUsager c, int choix) {
        switch (choix) {
            case 1:
                c.consulterOuverts();
                return true;
            case 2:
                c.consulterServices();
                return true;
            case 3:
                c.rechercherItineraire();
                return true;
            case 4:
                c.rechercherParcours();
                return true;
            default:
                return false;
        }
    }

    // Menu du gestionnaire : les 4 options usager + ses options à lui (5 à 10).
    // Entrée : c = le contrôleur gestionnaire
    // Sortie : rien
    private void menuGestionnaire(ControleurGestionnaire c) {
        List<String> options = new ArrayList<>(OPTIONS_USAGER);
        options.addAll(Arrays.asList(
                "Ouvrir / fermer un élément",
                "Simuler l'impact d'une fermeture",
                "Accessibilité actuelle du domaine",
                "Indicateurs de saturation des remontées",
                "Simuler une amélioration de capacité",
                "Planifier le damage des pistes"));
        int choix = new OutilsSaisie(vue).choisir(titre("Poste gestionnaire"), options);
        switch (choix) {
            case 5:
                c.changerEtat();
                break;
            case 6:
                c.analyserFermeture();
                break;
            case 7:
                c.etatAccessibilite();
                break;
            case 8:
                c.indicateursSaturation();
                break;
            case 9:
                c.simulerAmelioration();
                break;
            case 10:
                c.planifierDamage();
                break;
            default:
                // choix 1 à 4 : ce sont les options usager.
                // ça marche car ControleurGestionnaire hérite de ControleurUsager
                if (!executerUsager(c, choix)) {
                    deconnecter(); // 0 = retour
                }
        }
    }

    // Menu de l'administrateur.
    // Entrée : rien
    // Sortie : rien
    private void menuAdministrateur() {
        ControleurAdministrateur c = new ControleurAdministrateur(application, vue);
        int choix = new OutilsSaisie(vue).choisir(titre("Poste administrateur"), Arrays.asList(
                "Charger un domaine", "Choisir le domaine actif", "Lister les domaines chargés",
                "Sauvegarder le domaine actif"));
        switch (choix) {
            case 1:
                c.chargerDomaine();
                break;
            case 2:
                c.choisirDomaineActif();
                break;
            case 3:
                c.listerDomaines();
                break;
            case 4:
                c.sauvegarder();
                break;
            default:
                deconnecter();
        }
    }

    // Construit le titre du menu, ex. "Borne B1 - Usager - domaine : Risoul - La Forêt Blanche".
    // Entrée : poste = le type de poste (ex. Borne, Poste gestionnaire)
    // Sortie : le titre du menu
    private String titre(String poste) {
        DomaineSkiable d = application.getDomaineActif();
        return poste + (borne != null ? " " + borne.getId() : "") + " - " + utilisateur.getNom()
                + " - domaine : " + (d != null ? d.getNom() : "aucun");
    }

    // Ferme la session : la boucle de demarrer() s'arrête et on revient au choix du poste.
    // Entrée : rien
    // Sortie : rien
    public void deconnecter() {
        active = false;
        vue.afficherMessage("Session fermée.");
    }

    // Renvoie la borne de la session.
    // Entrée : rien
    // Sortie : la borne (null pour un poste du personnel)
    public Borne getBorne() {
        return borne;
    }

    // Renvoie l'utilisateur connecté.
    // Entrée : rien
    // Sortie : l'utilisateur
    public Utilisateur getUtilisateur() {
        return utilisateur;
    }

    // Change l'utilisateur connecté.
    // Entrée : utilisateur = le nouvel utilisateur
    // Sortie : rien
    public void setUtilisateur(Utilisateur utilisateur) {
        this.utilisateur = utilisateur;
    }

    // Indique si la session est en cours.
    // Entrée : rien
    // Sortie : true si la session est active
    public boolean estActive() {
        return active;
    }
}
