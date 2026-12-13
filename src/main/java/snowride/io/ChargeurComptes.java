package snowride.io;

import snowride.modele.utilisateurs.Administrateur;
import snowride.modele.utilisateurs.Gestionnaire;
import snowride.modele.utilisateurs.Personnel;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

// Charge le fichier comptes.txt, qui contient les comptes du personnel
// (gestionnaires et administrateurs). Les usagers n'ont pas de compte, ils utilisent les bornes.
// Exemple de fichier :
// <pre>
// [COMPTES]
// # identifiant ; mot de passe ; role (ADMINISTRATEUR ou GESTIONNAIRE)
// admin;admin123;ADMINISTRATEUR
// </pre>
// Les mots de passe sont écrits en clair : c'est une simplification,
// acceptable pour une simulation en console (dans une vraie appli on les chiffrerait).
// Source : format de fichier défini dans notre rapport + documentation Java (java.nio.file.Files)
public class ChargeurComptes {

    // Constructeur vide, il n'y a rien à initialiser.
    // Entrée : rien
    // Sortie : rien (constructeur : il crée l'objet)
    public ChargeurComptes() {
    }

    // Lit le fichier et crée un objet par compte.
    // Entrée : chemin = chemin du fichier
    // Sortie : la liste des comptes du personnel
    // Erreur : lance FormatFichierException si le fichier est absent ou mal écrit
    public List<Personnel> charger(String chemin) throws FormatFichierException {
        // une seule section possible dans ce fichier : [COMPTES]
        LecteurSections f = new LecteurSections(chemin, Collections.singletonList("COMPTES"));
        if (!f.contient("COMPTES")) {
            throw new FormatFichierException(chemin, 0, "section [COMPTES] manquante");
        }

        // on renvoie une liste de Personnel : grâce à l'héritage elle peut contenir
        // des Administrateur et des Gestionnaire en même temps
        List<Personnel> comptes = new ArrayList<>();
        Set<String> ids = new HashSet<>(); // pour repérer les identifiants en double

        for (LecteurSections.Ligne l : f.section("COMPTES")) {
            f.verifierNbChamps(l, 3, "identifiant;mdp;role");
            String id = l.champs[0];
            // add() renvoie false si l'identifiant existait déjà → deux comptes avec le même nom
            if (!ids.add(id)) {
                throw new FormatFichierException(chemin, l.numero, "identifiant en double : " + id);
            }
            // on met le rôle en majuscules sans accents pour accepter "Gestionnaire", "gestionnaire"...
            String role = LecteurSections.normaliser(l.champs[2]);
            // selon le rôle, on crée le bon type d'objet
            switch (role) {
                case "ADMINISTRATEUR":
                    comptes.add(new Administrateur(id, l.champs[1]));
                    break;
                case "GESTIONNAIRE":
                    comptes.add(new Gestionnaire(id, l.champs[1]));
                    break;
                default:
                    throw new FormatFichierException(chemin, l.numero,
                            "rôle invalide « " + l.champs[2] + " » (ADMINISTRATEUR ou GESTIONNAIRE)");
            }
        }
        return comptes;
    }
}
