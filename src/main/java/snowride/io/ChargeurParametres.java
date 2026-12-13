package snowride.io;

import snowride.modele.domaine.Parametres;
import snowride.modele.enums.Niveau;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.Set;

// Charge le fichier parametres.txt, commun à tous les domaines.
// Il contient la vitesse moyenne de chaque niveau de piste (pour calculer la durée d'une descente)
// et la fréquentation estimée du domaine (pour l'analyse de saturation).
// Exemple de fichier :
// <pre>
// [VITESSES]
// # niveau ; vitesse moyenne en km/h
// VERTE;15
// BLEUE;20
// ROUGE;25
// NOIRE;30
// [GENERAL]
// # cle ; valeur
// frequentation;3000
// </pre>
// Source : format de fichier défini dans notre rapport + documentation Java (java.nio.file.Files)
public class ChargeurParametres {

    // Constructeur vide, il n'y a rien à initialiser.
    // Entrée : rien
    // Sortie : rien (constructeur : il crée l'objet)
    public ChargeurParametres() {
    }

    // Lit le fichier et renvoie les paramètres.
    // Entrée : chemin = chemin du fichier
    // Sortie : les paramètres chargés
    // Erreur : lance FormatFichierException si le fichier est absent ou mal écrit
    public Parametres charger(String chemin) throws FormatFichierException {
        // on laisse LecteurSections lire le fichier et le découper en sections
        // seules les sections VITESSES et GENERAL sont acceptées dans ce fichier
        LecteurSections f = new LecteurSections(chemin, Arrays.asList("VITESSES", "GENERAL"));
        if (!f.contient("VITESSES")) {
            throw new FormatFichierException(chemin, 0, "section [VITESSES] manquante");
        }

        Parametres p = new Parametres();
        // on retient les niveaux déjà lus pour repérer les doublons et les oublis
        // EnumSet = un Set spécial pour les enums, simple et rapide
        Set<Niveau> lus = EnumSet.noneOf(Niveau.class);

        // ---- section [VITESSES] : une ligne "niveau;vitesse" par niveau ----
        for (LecteurSections.Ligne l : f.section("VITESSES")) {
            f.verifierNbChamps(l, 2, "niveau;vitesse");
            Niveau n = f.enumeration(l, 0, Niveau.class); // ex. "BLEUE" → Niveau.BLEUE
            double v = f.reelPositif(l, 1, "vitesse");
            // une vitesse de 0 ferait une division par zéro dans le calcul de la durée
            if (v == 0) {
                throw new FormatFichierException(chemin, l.numero, "la vitesse doit être strictement positive");
            }
            // add() renvoie false si le niveau était déjà dans le Set → doublon
            if (!lus.add(n)) {
                throw new FormatFichierException(chemin, l.numero, "niveau en double : " + n);
            }
            p.setVitesse(n, v);
        }

        // il faut une vitesse pour les 4 niveaux, sinon on ne pourrait pas calculer certaines durées
        if (lus.size() != Niveau.values().length) {
            // on calcule les niveaux manquants pour les afficher dans le message
            Set<Niveau> manquants = EnumSet.allOf(Niveau.class);
            manquants.removeAll(lus);
            throw new FormatFichierException(chemin, f.ligneSection("VITESSES"),
                    "vitesse manquante pour : " + manquants);
        }

        // ---- section [GENERAL] (facultative) : lignes "cle;valeur" ----
        for (LecteurSections.Ligne l : f.section("GENERAL")) {
            f.verifierNbChamps(l, 2, "cle;valeur");
            // pour l'instant il n'y a qu'un seul paramètre possible : la fréquentation
            if (LecteurSections.normaliser(l.champs[0]).equals("FREQUENTATION")) {
                p.setFrequentation(f.entierPositif(l, 1, "frequentation"));
            } else {
                throw new FormatFichierException(chemin, l.numero, "paramètre inconnu : " + l.champs[0]);
            }
        }
        return p;
    }
}
