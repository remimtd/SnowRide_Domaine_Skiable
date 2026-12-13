package snowride.io;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Classe outil qui lit nos fichiers texte et les découpe en sections.
// Elle est utilisée par les 3 chargeurs (domaine, paramètres, comptes),
// comme ça on n'écrit pas 3 fois le même code de lecture.
// Format des fichiers :
// - une section commence par un titre entre crochets, ex. [POINTS]
// - ensuite un élément par ligne, avec les champs séparés par des ;
// - les lignes vides et celles qui commencent par # (commentaires) sont ignorées
// On lit le fichier avec Files.readAllLines, sans bibliothèque externe (demandé par le sujet).
// Source : format de fichier défini dans notre rapport + documentation Java (java.nio.file.Files)
final class LecteurSections {

    // Une ligne utile du fichier : ses champs déjà découpés + son numéro de ligne
    // (on garde le numéro pour pouvoir dire où est l'erreur dans le message).
    static final class Ligne {
        final int numero;
        final String[] champs;

        // Crée une ligne lue.
        // Entrée : numero = le numéro de la ligne dans le fichier
        // Entrée : champs = les champs de la ligne (séparés par ;)
        // Sortie : rien (constructeur : il crée l'objet)
        Ligne(int numero, String[] champs) {
            this.numero = numero;
            this.champs = champs;
        }
    }

    private final String fichier;
    // pour chaque nom de section, la liste de ses lignes
    // LinkedHashMap pour garder l'ordre du fichier
    private final Map<String, List<Ligne>> sections = new LinkedHashMap<>();
    // numéro de ligne où commence chaque section (utile pour les messages d'erreur)
    private final Map<String, Integer> debutSection = new LinkedHashMap<>();

    // Lit tout le fichier et range chaque ligne dans sa section.
    // Entrée : chemin = chemin du fichier
    // Entrée : sectionsAutorisees = noms des sections qu'on accepte dans ce fichier
    // Sortie : rien (constructeur : il crée l'objet)
    // Erreur : lance FormatFichierException si le fichier n'existe pas, est illisible ou mal écrit
    LecteurSections(String chemin, Collection<String> sectionsAutorisees) throws FormatFichierException {
        this.fichier = chemin;
        List<String> lignes;
        try {
            Path p = Paths.get(chemin);
            lignes = Files.readAllLines(p, StandardCharsets.UTF_8);
        } catch (NoSuchFileException e) {
            // cas à part pour avoir un message plus clair
            throw new FormatFichierException(chemin, 0, "fichier introuvable");
        } catch (IOException | RuntimeException e) {
            throw new FormatFichierException(chemin, 0, "fichier illisible (" + e.getMessage() + ")");
        }

        String courante = null; // section dans laquelle on est en ce moment
        for (int i = 0; i < lignes.size(); i++) {
            String brute = lignes.get(i);
            // certains éditeurs (Bloc-notes) ajoutent un caractère invisible au début du fichier (le BOM), on l'enlève
            if (i == 0 && brute.startsWith("﻿")) {
                brute = brute.substring(1);
            }
            String l = brute.trim();
            // on saute les lignes vides et les commentaires
            if (l.isEmpty() || l.startsWith("#")) {
                continue;
            }
            int num = i + 1; // i commence à 0 mais les lignes d'un fichier commencent à 1

            // c'est un titre de section
            if (l.startsWith("[")) {
                if (!l.endsWith("]")) {
                    throw new FormatFichierException(chemin, num, "en-tête de section mal fermé : " + l);
                }
                courante = normaliser(l.substring(1, l.length() - 1)); // on enlève les crochets
                if (!sectionsAutorisees.contains(courante)) {
                    throw new FormatFichierException(chemin, num, "section inconnue : [" + courante + "]");
                }
                if (sections.containsKey(courante)) {
                    throw new FormatFichierException(chemin, num, "section en double : [" + courante + "]");
                }
                sections.put(courante, new ArrayList<>());
                debutSection.put(courante, num);
                continue;
            }

            // une ligne de données doit forcément être dans une section
            if (courante == null) {
                throw new FormatFichierException(chemin, num, "ligne en dehors de toute section");
            }
            // on découpe la ligne au niveau des ;
            // le -1 permet de garder les champs vides à la fin (sinon split les supprime et on ne verrait pas l'erreur)
            String[] champs = l.split(";", -1);
            for (int k = 0; k < champs.length; k++) {
                champs[k] = champs[k].trim(); // on enlève les espaces en trop
            }
            sections.get(courante).add(new Ligne(num, champs));
        }
    }

    // Indique si le fichier ne contient aucune section.
    // Entrée : rien
    // Sortie : true si aucune section n'a été trouvée
    boolean estVide() {
        return sections.isEmpty();
    }

    // Indique si une section est présente dans le fichier.
    // Entrée : nom = nom de la section
    // Sortie : true si la section est présente
    boolean contient(String nom) {
        return sections.containsKey(nom);
    }

    // Renvoie les lignes d'une section.
    // Entrée : nom = nom de la section
    // Sortie : ses lignes (liste vide si la section n'existe pas, pour éviter un null)
    List<Ligne> section(String nom) {
        return sections.getOrDefault(nom, new ArrayList<>());
    }

    // Renvoie le numéro de la ligne où commence une section.
    // Entrée : nom = nom de la section
    // Sortie : le numéro de ligne (0 si la section n'existe pas)
    int ligneSection(String nom) {
        return debutSection.getOrDefault(nom, 0);
    }

    // Renvoie le chemin du fichier lu.
    // Entrée : rien
    // Sortie : le chemin du fichier
    String getFichier() {
        return fichier;
    }

    // ---------- petites méthodes de vérification utilisées par les chargeurs ----------

    // Vérifie qu'une ligne a le bon nombre de champs et qu'aucun n'est vide.
    // Entrée : l = la ligne
    // Entrée : nb = nombre de champs attendu
    // Entrée : format = le format attendu (affiché dans le message d'erreur pour aider)
    // Sortie : rien
    // Erreur : lance FormatFichierException si le nombre de champs est faux ou si un champ est vide
    void verifierNbChamps(Ligne l, int nb, String format) throws FormatFichierException {
        if (l.champs.length != nb) {
            throw new FormatFichierException(fichier, l.numero,
                    "nombre de champs incorrect (" + l.champs.length + " au lieu de " + nb + ") ; format : " + format);
        }
        for (int i = 0; i < l.champs.length; i++) {
            if (l.champs[i].isEmpty()) {
                throw new FormatFichierException(fichier, l.numero, "champ n°" + (i + 1) + " vide ; format : " + format);
            }
        }
    }

    // Lit un entier positif ou nul (ex. altitude, capacité).
    // Entrée : l = la ligne
    // Entrée : index = position du champ dans la ligne
    // Entrée : nom = nom du champ (pour le message d'erreur)
    // Sortie : la valeur lue
    // Erreur : lance FormatFichierException si ce n'est pas un entier >= 0
    int entierPositif(Ligne l, int index, String nom) throws FormatFichierException {
        // on réutilise reelPositif puis on vérifie qu'il n'y a pas de virgule
        double v = reelPositif(l, index, nom);
        if (v != Math.floor(v)) {
            throw new FormatFichierException(fichier, l.numero, nom + " doit être un entier : " + l.champs[index]);
        }
        return (int) v;
    }

    // Lit un nombre réel positif ou nul (ex. longueur).
    // Entrée : l = la ligne
    // Entrée : index = position du champ
    // Entrée : nom = nom du champ
    // Sortie : la valeur lue
    // Erreur : lance FormatFichierException si ce n'est pas un nombre >= 0
    double reelPositif(Ligne l, int index, String nom) throws FormatFichierException {
        double v;
        try {
            // on accepte aussi la virgule française (12,5 → 12.5)
            v = Double.parseDouble(l.champs[index].replace(',', '.'));
        } catch (NumberFormatException e) {
            throw new FormatFichierException(fichier, l.numero, nom + " n'est pas un nombre : " + l.champs[index]);
        }
        // on refuse les négatifs et les valeurs bizarres (NaN, infini)
        if (v < 0 || Double.isNaN(v) || Double.isInfinite(v)) {
            throw new FormatFichierException(fichier, l.numero, nom + " doit être positif : " + l.champs[index]);
        }
        return v;
    }

    // Lit une valeur d'enum (ex. "BLEUE" → Niveau.BLEUE).
    // On ignore les majuscules et les accents, donc "Fermé" marche aussi pour FERME.
    // Méthode générique : elle marche pour n'importe quel enum (Niveau, Etat, TypeRemontee...).
    // Entrée : l = la ligne
    // Entrée : index = position du champ
    // Entrée : classe = la classe de l'enum (ex. Niveau.class)
    // Sortie : la constante trouvée
    // Erreur : lance FormatFichierException si la valeur n'existe pas dans l'enum
    <E extends Enum<E>> E enumeration(Ligne l, int index, Class<E> classe) throws FormatFichierException {
        String v = normaliser(l.champs[index]).replace(' ', '_').replace('-', '_');
        try {
            return Enum.valueOf(classe, v);
        } catch (IllegalArgumentException e) {
            // valeur inconnue : on liste les valeurs possibles dans le message pour aider l'utilisateur
            StringBuilder ok = new StringBuilder();
            for (E c : classe.getEnumConstants()) {
                ok.append(ok.length() == 0 ? "" : ", ").append(c.name());
            }
            throw new FormatFichierException(fichier, l.numero, "valeur invalide « " + l.champs[index]
                    + " » pour " + classe.getSimpleName() + " (valeurs possibles : " + ok + ")");
        }
    }

    // Met un texte en majuscules et enlève les accents (ex. "Fermé" → "FERME").
    // Entrée : s = le texte
    // Sortie : le texte normalisé
    static String normaliser(String s) {
        // NFD sépare chaque lettre de son accent (é → e + ´), puis on supprime les accents avec la regex
        String n = Normalizer.normalize(s.trim(), Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return n.toUpperCase();
    }
}
