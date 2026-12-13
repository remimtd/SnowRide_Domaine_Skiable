package snowride.controleur;

import snowride.io.ChargeurComptes;
import snowride.io.ChargeurDomaine;
import snowride.io.ChargeurParametres;
import snowride.io.FormatFichierException;
import snowride.modele.domaine.Borne;
import snowride.modele.domaine.DomaineSkiable;
import snowride.modele.domaine.Parametres;
import snowride.modele.utilisateurs.Administrateur;
import snowride.modele.utilisateurs.Gestionnaire;
import snowride.modele.utilisateurs.Personnel;
import snowride.modele.utilisateurs.Usager;
import snowride.vue.FinSaisieException;
import snowride.vue.Vue;
import snowride.vue.VueConsole;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Classe principale du programme console (contient le main) et contrôleur principal.
// Elle garde en mémoire : les domaines chargés, le domaine actif, les comptes du personnel
// et les sessions ouvertes.
// Le menu principal simule plusieurs postes en même temps (les bornes des usagers,
// le poste du gestionnaire et celui de l'administrateur). Tous travaillent sur le même domaine,
// donc une fermeture faite par le gestionnaire est vue tout de suite sur les bornes.
// Lancement : java snowride.controleur.Application [dossierDonnees]
// (par défaut le dossier "donnees").
// Source : cas d'utilisation (UC) de notre rapport + cours de POO Java (modèle MVC)
public class Application {
    private final List<DomaineSkiable> domaines = new ArrayList<>(); // tous les domaines chargés
    private DomaineSkiable domaineActif;                             // celui utilisé par les bornes
    private final List<Personnel> comptes = new ArrayList<>();       // comptes lus dans comptes.txt
    private final Map<Borne, Session> sessions = new LinkedHashMap<>(); // une session par borne
    private Parametres parametres = new Parametres();                // valeurs par défaut si le fichier manque
    private final Vue vue;

    // Crée l'application.
    // Entrée : vue = la vue utilisée par toutes les sessions (console, ou autre pour les tests)
    // Sortie : rien (constructeur : il crée l'objet)
    public Application(Vue vue) {
        // on passe la vue en paramètre au lieu de la créer ici :
        // comme ça on peut utiliser une autre vue (tests, interface graphique) sans toucher à cette classe
        this.vue = vue;
    }

    // Point d'entrée du programme.
    // Entrée : args = args[0] facultatif : dossier des données
    // Sortie : rien
    public static void main(String[] args) {
        String dossier = args.length > 0 ? args[0] : "donnees";
        Application app = new Application(new VueConsole());
        app.initialiser(dossier);
        try {
            app.boucle();
        } catch (FinSaisieException e) {
            // arrive si l'entrée est fermée (ex. Ctrl+D) : on quitte proprement au lieu de planter
            System.out.println("Fin de la saisie : au revoir.");
        }
    }

    // Charge tous les fichiers au démarrage : paramètres, comptes, puis tous les domaines
    // du dossier "domaines". Si un fichier est faux, on affiche l'erreur et on continue avec les autres.
    // Entrée : dossier = dossier des données
    // Sortie : rien
    public void initialiser(String dossier) {
        vue.afficherMessage("SnowRide - gestion d'un domaine skiable");
        try {
            parametres = new ChargeurParametres().charger(dossier + File.separator + "parametres.txt");
        } catch (FormatFichierException e) {
            // pas bloquant : on garde les vitesses par défaut
            vue.afficherErreur(e.getMessageComplet() + " -> vitesses par défaut utilisées");
        }
        try {
            comptes.addAll(new ChargeurComptes().charger(dossier + File.separator + "comptes.txt"));
        } catch (FormatFichierException e) {
            // pas bloquant non plus : les bornes usagers marchent quand même
            vue.afficherErreur(e.getMessageComplet() + " -> aucun compte personnel");
        }

        // on récupère tous les fichiers .txt du dossier domaines
        // File.separator = "/" ou "\" selon le système, pour que ça marche sur Windows et Linux
        File rep = new File(dossier, "domaines");
        File[] fichiers = rep.listFiles((d, n) -> n.toLowerCase().endsWith(".txt"));
        if (fichiers == null) {
            vue.afficherErreur("Dossier introuvable : " + rep.getPath());
            return;
        }
        // on trie pour charger le domaine réel (foret_blanche_risoul) en premier :
        // le premier domaine chargé devient le domaine actif
        Arrays.sort(fichiers, (a, b) -> {
            boolean ra = a.getName().startsWith("foret");
            boolean rb = b.getName().startsWith("foret");
            return ra == rb ? a.getName().compareTo(b.getName()) : (ra ? -1 : 1);
        });
        ChargeurDomaine chargeur = new ChargeurDomaine(parametres);
        for (File f : fichiers) {
            // un try par fichier : un fichier faux n'empêche pas de charger les autres
            try {
                DomaineSkiable d = chargeur.charger(f.getPath());
                ajouterDomaine(d);
                vue.afficherMessage("  Domaine chargé : " + d.resume());
            } catch (FormatFichierException e) {
                vue.afficherErreur(e.getMessageComplet());
            }
        }
    }

    // Boucle principale : on choisit un poste (borne, gestionnaire ou admin),
    // on ouvre la session correspondante, et on recommence jusqu'à "Quitter".
    // Entrée : rien
    // Sortie : rien
    public void boucle() {
        OutilsSaisie saisie = new OutilsSaisie(vue);
        while (true) {
            // on reconstruit le menu à chaque tour, car le domaine actif (et donc ses bornes) peut avoir changé
            List<String> options = new ArrayList<>();
            List<Borne> bornes = new ArrayList<>();
            if (domaineActif != null) {
                bornes.addAll(domaineActif.getBornes());
                for (Borne b : bornes) {
                    options.add("Borne usager " + b.getId() + " (" + b.getPoint() + ")");
                }
                // si le domaine n'a pas de borne, on propose quand même une borne "libre"
                if (bornes.isEmpty()) {
                    options.add("Borne usager (sans point par défaut)");
                }
            }
            int nbBornes = options.size();
            options.add("Poste gestionnaire (connexion)");
            options.add("Poste administrateur (connexion)");
            String titre = "SnowRide - choix du poste - domaine actif : "
                    + (domaineActif != null ? domaineActif.getNom() : "aucun");
            int c = saisie.choisir(titre, options);
            if (c == 0) {
                vue.afficherMessage("Au revoir !");
                return;
            }
            if (c <= nbBornes) {
                // poste usager : pas de connexion, on ouvre directement la session de la borne
                Borne b = bornes.isEmpty() ? null : bornes.get(c - 1);
                ouvrirSession(b).demarrer();
            } else {
                // poste du personnel : il faut se connecter
                boolean gestion = c == nbBornes + 1; // true = poste gestionnaire, false = poste admin
                String id = vue.lireTexte("Identifiant :");
                String mdp = vue.lireTexte("Mot de passe :");
                Personnel p = connecter(id, mdp);
                if (p == null) {
                    vue.afficherErreur("Accès refusé : identifiant ou mot de passe incorrect.");
                } else if (gestion && !(p instanceof Gestionnaire) || !gestion && !(p instanceof Administrateur)) {
                    // bon mot de passe mais mauvais poste (ex. un admin sur le poste gestionnaire)
                    vue.afficherErreur("Accès refusé : le compte " + p.getIdentifiant() + " n'a pas le rôle requis.");
                } else {
                    new Session(null, p, vue, this).demarrer();
                }
            }
        }
    }

    // Ajoute un domaine à la liste. Le premier ajouté devient le domaine actif.
    // Entrée : d = le domaine
    // Sortie : rien
    public void ajouterDomaine(DomaineSkiable d) {
        domaines.add(d);
        if (domaineActif == null) {
            domaineActif = d;
        }
    }

    // Change le domaine actif (fait par l'administrateur).
    // Les sessions des bornes sont supprimées car elles concernaient l'ancien domaine.
    // Entrée : d = le nouveau domaine actif
    // Sortie : rien
    public void changerDomaine(DomaineSkiable d) {
        if (!domaines.contains(d)) {
            throw new IllegalArgumentException("Domaine non chargé : " + d);
        }
        domaineActif = d;
        sessions.clear();
    }

    // Renvoie la session d'une borne. Une borne = une session :
    // si elle existe déjà on la réutilise, sinon on la crée.
    // Entrée : b = la borne (null pour une borne sans point par défaut)
    // Sortie : la session
    public Session ouvrirSession(Borne b) {
        if (b == null) {
            return new Session(null, new Usager(), vue, this);
        }
        // computeIfAbsent : crée la session seulement si la borne n'en a pas encore
        return sessions.computeIfAbsent(b, k -> new Session(k, new Usager(), vue, this));
    }

    // Vérifie l'identifiant et le mot de passe d'un membre du personnel.
    // Entrée : id = identifiant
    // Entrée : mdp = mot de passe
    // Sortie : le compte trouvé, ou null si la connexion échoue
    public Personnel connecter(String id, String mdp) {
        for (Personnel p : comptes) {
            if (p.getIdentifiant().equals(id) && p.verifierMDP(mdp)) {
                return p;
            }
        }
        return null;
    }

    // Renvoie la liste des domaines chargés.
    // Entrée : rien
    // Sortie : les domaines (liste non modifiable, pour qu'on ne puisse pas la changer de l'extérieur)
    public List<DomaineSkiable> getDomaines() {
        return Collections.unmodifiableList(domaines);
    }

    // Renvoie le domaine actif.
    // Entrée : rien
    // Sortie : le domaine actif (peut être null si aucun domaine n'est chargé)
    public DomaineSkiable getDomaineActif() {
        return domaineActif;
    }

    // Renvoie les paramètres globaux (vitesses...).
    // Entrée : rien
    // Sortie : les paramètres
    public Parametres getParametres() {
        return parametres;
    }

    // Renvoie les comptes du personnel.
    // Entrée : rien
    // Sortie : les comptes (liste non modifiable)
    public List<Personnel> getComptes() {
        return Collections.unmodifiableList(comptes);
    }
}
