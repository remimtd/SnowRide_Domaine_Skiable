package snowride.io;

import snowride.modele.domaine.Borne;
import snowride.modele.domaine.DomaineSkiable;
import snowride.modele.domaine.Piste;
import snowride.modele.domaine.Point;
import snowride.modele.domaine.Remontee;
import snowride.modele.domaine.Service;
import snowride.modele.domaine.Zone;

import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Locale;

// Sauvegarde un domaine dans un fichier texte.
// On réécrit exactement le même format que celui lu par ChargeurDomaine,
// comme ça on peut recharger le fichier après (avec les pistes fermées, etc.).
// Source : format de fichier défini dans notre rapport + documentation Java (java.nio.file.Files)
public class SauvegardeDomaine {

    // Constructeur vide, il n'y a rien à initialiser.
    // Entrée : rien
    // Sortie : rien (constructeur : il crée l'objet)
    public SauvegardeDomaine() {
    }

    // Écrit tout le domaine dans un fichier, section par section.
    // Entrée : d = le domaine à sauvegarder
    // Entrée : chemin = le fichier de destination (s'il existe déjà, il est écrasé)
    // Sortie : rien
    // Erreur : lance FormatFichierException si on n'arrive pas à écrire le fichier
    public void sauvegarder(DomaineSkiable d, String chemin) throws FormatFichierException {
        // try-with-resources : le fichier se ferme tout seul à la fin, même s'il y a une erreur
        try (PrintWriter w = new PrintWriter(Files.newBufferedWriter(Paths.get(chemin), StandardCharsets.UTF_8))) {
            w.println("# Domaine sauvegardé par SnowRide");

            // nom du domaine
            w.println("[DOMAINE]");
            w.println(d.getNom());
            w.println();

            // les zones (secteurs du domaine)
            w.println("[ZONES]");
            w.println("# idZone;nom");
            for (Zone z : d.getZones()) {
                w.println(z.getId() + ";" + z.getNom());
            }
            w.println();

            // les points = les sommets du graphe
            w.println("[POINTS]");
            w.println("# idPoint;nom;altitude;idZone");
            for (Point p : d.getPoints()) {
                w.println(p.getId() + ";" + p.getNom() + ";" + p.getAltitude() + ";" + p.getZone().getId());
            }
            w.println();

            // les entrées du domaine (là où les skieurs arrivent)
            w.println("[ENTREES]");
            for (Point p : d.getEntrees()) {
                w.println(p.getId());
            }
            w.println();

            // les pistes = arcs de descente
            // on sauvegarde aussi l'état (OUVERT/FERME) pour garder les fermetures
            w.println("[PISTES]");
            w.println("# idPiste;nom;idOrigine;idDestination;longueur;denivele;niveau;type;etat");
            for (Piste p : d.getPistes()) {
                w.println(String.join(";", p.getId(), p.getNom(), p.getOrigine().getId(),
                        p.getDestination().getId(), nombre(p.getLongueur()), String.valueOf(p.getDenivele()),
                        p.getNiveau().name(), p.getType().name(), p.getEtat().name()));
            }
            w.println();

            // les remontées = arcs de montée
            w.println("[REMONTEES]");
            w.println("# idRemontee;nom;idOrigine;idDestination;longueur;type;dureeTrajet;attenteMoyenne;capacite;etat");
            for (Remontee r : d.getRemontees()) {
                w.println(String.join(";", r.getId(), r.getNom(), r.getOrigine().getId(),
                        r.getDestination().getId(), nombre(r.getLongueur()), r.getType().name(),
                        String.valueOf(r.getDureeTrajet()), String.valueOf(r.getAttenteMoyenne()),
                        String.valueOf(r.getCapacite()), r.getEtat().name()));
            }
            w.println();

            // les services (restaurants, sanitaires...) rattachés à un point
            w.println("[SERVICES]");
            w.println("# idService;nom;idPoint;type;etat");
            for (Service s : d.getServices()) {
                w.println(String.join(";", s.getId(), s.getNom(), s.getPoint().getId(),
                        s.getType().name(), s.getEtat().name()));
            }
            w.println();

            // les bornes interactives
            w.println("[BORNES]");
            w.println("# idBorne;idPoint");
            for (Borne b : d.getBornes()) {
                w.println(b.getId() + ";" + b.getPoint().getId());
            }

            // PrintWriter ne lance pas d'exception tout seul, donc on vérifie à la main s'il y a eu un problème
            if (w.checkError()) {
                throw new IOException("erreur d'écriture");
            }
        } catch (IOException | RuntimeException e) {
            // on renvoie notre propre exception pour que le contrôleur affiche un message clair
            throw new FormatFichierException(chemin, 0, "sauvegarde impossible : " + e.getMessage());
        }
    }

    // Petit outil pour écrire les nombres proprement :
    // 1500.0 devient "1500", et 1500.5 devient "1500.50".
    // Locale.ROOT sert à avoir un point et pas une virgule (sinon le chargeur ne relirait pas bien).
    // Entrée : v = le nombre à écrire
    // Sortie : le nombre en texte
    private static String nombre(double v) {
        return v == Math.floor(v) ? String.valueOf((long) v) : String.format(Locale.ROOT, "%.2f", v);
    }
}
