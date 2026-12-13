package snowride.io;

import snowride.modele.domaine.Borne;
import snowride.modele.domaine.DomaineSkiable;
import snowride.modele.domaine.Parametres;
import snowride.modele.domaine.Piste;
import snowride.modele.domaine.Point;
import snowride.modele.domaine.Remontee;
import snowride.modele.domaine.Service;
import snowride.modele.domaine.Zone;
import snowride.modele.enums.Etat;
import snowride.modele.enums.Niveau;
import snowride.modele.enums.TypePiste;
import snowride.modele.enums.TypeRemontee;
import snowride.modele.enums.TypeService;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

// Charge un domaine skiable depuis un fichier texte (un fichier = un domaine).
// C'est ici qu'on construit le graphe : les points deviennent les sommets,
// les pistes et remontées deviennent les arcs.
// Format du fichier (défini dans le livrable 3) :
// <pre>
// [DOMAINE] nom
// [ZONES] idZone;nom
// [POINTS] idPoint;nom;altitude;idZone
// [ENTREES] idPoint
// [PISTES] idPiste;nom;idOrigine;idDestination;longueur;denivele;niveau;type;etat
// [REMONTEES] idRemontee;nom;idOrigine;idDestination;longueur;type;dureeTrajet;attenteMoyenne;capacite;etat
// [SERVICES] idService;nom;idPoint;type;etat
// [BORNES] idBorne;idPoint
// </pre>
// Au moindre problème (champ manquant, valeur négative, doublon, point qui n'existe pas...)
// on lève une FormatFichierException et on arrête tout : pas de domaine chargé à moitié.
// Source : format de fichier défini dans notre rapport + documentation Java (java.nio.file.Files)
public class ChargeurDomaine {

    // Les sections acceptées, dans l'ordre où on les traite.
    // L'ordre est important : il faut créer les zones avant les points (un point appartient à une zone),
    // et les points avant les pistes (une piste relie deux points).
    // Du coup l'ordre des sections dans le fichier n'a pas d'importance.
    static final List<String> SECTIONS = Arrays.asList(
            "DOMAINE", "ZONES", "POINTS", "ENTREES", "PISTES", "REMONTEES", "SERVICES", "BORNES");

    private final Parametres parametres; // les vitesses, à donner à chaque piste
    private LecteurSections fichier;     // le fichier lu et découpé en sections
    private DomaineSkiable domaine;      // le domaine en cours de construction

    // Crée le chargeur.
    // Entrée : parametres = paramètres globaux (vitesses par niveau), transmis aux pistes
    // Sortie : rien (constructeur : il crée l'objet)
    public ChargeurDomaine(Parametres parametres) {
        this.parametres = parametres;
    }

    // Lit le fichier, construit le domaine et vérifie qu'il est cohérent.
    // Entrée : chemin = chemin du fichier
    // Sortie : le domaine construit
    // Erreur : lance FormatFichierException si le fichier est absent, mal écrit ou incohérent
    public DomaineSkiable charger(String chemin) throws FormatFichierException {
        fichier = new LecteurSections(chemin, SECTIONS);
        if (fichier.estVide()) {
            throw new FormatFichierException(chemin, 0, "fichier vide : aucune section trouvée");
        }
        // la section [DOMAINE] doit contenir une seule ligne : le nom du domaine
        List<LecteurSections.Ligne> dom = fichier.section("DOMAINE");
        if (dom.size() != 1 || dom.get(0).champs.length != 1 || dom.get(0).champs[0].isEmpty()) {
            throw new FormatFichierException(chemin, fichier.ligneSection("DOMAINE"),
                    "la section [DOMAINE] doit contenir exactement une ligne : le nom du domaine");
        }
        domaine = new DomaineSkiable(dom.get(0).champs[0], parametres);
        domaine.setFichierSource(chemin); // on retient le fichier pour pouvoir resauvegarder dedans

        // on traite les autres sections dans l'ordre de la liste (on saute DOMAINE, déjà fait)
        for (String s : SECTIONS.subList(1, SECTIONS.size())) {
            lireSection(s, fichier.section(s));
        }
        // dernières vérifications sur le domaine complet
        verifierCoherence(domaine);
        // on ne renvoie le domaine que si tout s'est bien passé
        return domaine;
    }

    // Lit toutes les lignes d'une section et appelle la bonne méthode selon la section.
    // Entrée : nom = nom de la section
    // Entrée : lignes = lignes de la section
    // Sortie : rien
    // Erreur : lance FormatFichierException en cas de problème sur une ligne
    private void lireSection(String nom, List<LecteurSections.Ligne> lignes) throws FormatFichierException {
        for (LecteurSections.Ligne l : lignes) {
            try {
                switch (nom) {
                    case "ZONES":
                        lireZone(l);
                        break;
                    case "POINTS":
                        lirePoint(l);
                        break;
                    case "ENTREES":
                        // une entrée = juste l'identifiant d'un point existant
                        fichier.verifierNbChamps(l, 1, "idPoint");
                        domaine.ajouterEntree(point(l, 0));
                        break;
                    case "PISTES":
                        lirePiste(l);
                        break;
                    case "REMONTEES":
                        lireRemontee(l);
                        break;
                    case "SERVICES":
                        lireService(l);
                        break;
                    case "BORNES":
                        fichier.verifierNbChamps(l, 2, "idBorne;idPoint");
                        domaine.ajouterBorne(new Borne(l.champs[0], point(l, 1)));
                        break;
                    default:
                        break;
                }
            } catch (IllegalArgumentException e) {
                // DomaineSkiable lance une IllegalArgumentException quand un identifiant est en double :
                // on la transforme en FormatFichierException pour ajouter le fichier et le numéro de ligne
                throw new FormatFichierException(fichier.getFichier(), l.numero, e.getMessage());
            }
        }
    }

    // Lit une ligne de la section [ZONES] : idZone;nom.
    // Entrée : l = la ligne lue dans le fichier
    // Sortie : rien
    private void lireZone(LecteurSections.Ligne l) throws FormatFichierException {
        fichier.verifierNbChamps(l, 2, "idZone;nom");
        domaine.ajouterZone(new Zone(l.champs[0], l.champs[1]));
    }

    // Lit une ligne de la section [POINTS] : idPoint;nom;altitude;idZone. Un point = un sommet du graphe.
    // Entrée : l = la ligne lue dans le fichier
    // Sortie : rien
    private void lirePoint(LecteurSections.Ligne l) throws FormatFichierException {
        fichier.verifierNbChamps(l, 4, "idPoint;nom;altitude;idZone");
        int alt = fichier.entierPositif(l, 2, "altitude");
        // la zone doit déjà exister (c'est pour ça qu'on lit les zones en premier)
        Zone z = domaine.getZone(l.champs[3]);
        if (z == null) {
            throw new FormatFichierException(fichier.getFichier(), l.numero, "zone inexistante : " + l.champs[3]);
        }
        domaine.ajouterPoint(new Point(l.champs[0], l.champs[1], alt, z));
    }

    // Lit une ligne de la section [PISTES]. Une piste = un arc de descente (origine → destination).
    // Entrée : l = la ligne lue dans le fichier
    // Sortie : rien
    private void lirePiste(LecteurSections.Ligne l) throws FormatFichierException {
        String format = "idPiste;nom;idOrigine;idDestination;longueur;denivele;niveau;type;etat";
        fichier.verifierNbChamps(l, 9, format);
        Point o = point(l, 2); // point de départ (en haut)
        Point d = point(l, 3); // point d'arrivée (en bas)
        double longueur = fichier.reelPositif(l, 4, "longueur");
        // une longueur nulle donnerait une durée nulle → boucles infinies possibles dans les algos
        if (longueur == 0) {
            throw new FormatFichierException(fichier.getFichier(), l.numero, "la longueur d'une piste doit être > 0");
        }
        int denivele = fichier.entierPositif(l, 5, "denivele");
        Niveau n = fichier.enumeration(l, 6, Niveau.class);
        TypePiste t = fichier.enumeration(l, 7, TypePiste.class);
        Etat e = fichier.enumeration(l, 8, Etat.class);
        // pas de boucle sur un même point
        if (o == d) {
            throw new FormatFichierException(fichier.getFichier(), l.numero, "une piste doit relier deux points distincts");
        }
        // vérification de bon sens : une piste descend forcément
        if (o.getAltitude() < d.getAltitude()) {
            throw new FormatFichierException(fichier.getFichier(), l.numero,
                    "une piste doit descendre : altitude de " + o.getId() + " < altitude de " + d.getId());
        }
        // ajouterTroncon met aussi à jour les listes d'adjacence des deux points
        domaine.ajouterTroncon(new Piste(l.champs[0], l.champs[1], o, d, longueur, denivele, n, t, e, parametres));
    }

    // Lit une ligne de la section [REMONTEES]. Une remontée = un arc de montée.
    // Entrée : l = la ligne lue dans le fichier
    // Sortie : rien
    private void lireRemontee(LecteurSections.Ligne l) throws FormatFichierException {
        String format = "idRemontee;nom;idOrigine;idDestination;longueur;type;dureeTrajet;attenteMoyenne;capacite;etat";
        fichier.verifierNbChamps(l, 10, format);
        Point o = point(l, 2); // en bas
        Point d = point(l, 3); // en haut
        double longueur = fichier.reelPositif(l, 4, "longueur");
        TypeRemontee t = fichier.enumeration(l, 5, TypeRemontee.class);
        int duree = fichier.entierPositif(l, 6, "dureeTrajet");
        int attente = fichier.entierPositif(l, 7, "attenteMoyenne");
        int capacite = fichier.entierPositif(l, 8, "capacite");
        Etat e = fichier.enumeration(l, 9, Etat.class);
        // même raison que pour les pistes : une durée nulle poserait problème
        if (duree == 0) {
            throw new FormatFichierException(fichier.getFichier(), l.numero, "la durée de trajet doit être > 0");
        }
        if (o == d) {
            throw new FormatFichierException(fichier.getFichier(), l.numero, "une remontée doit relier deux points distincts");
        }
        // une remontée monte forcément
        if (o.getAltitude() > d.getAltitude()) {
            throw new FormatFichierException(fichier.getFichier(), l.numero,
                    "une remontée doit monter : altitude de " + o.getId() + " > altitude de " + d.getId());
        }
        domaine.ajouterTroncon(new Remontee(l.champs[0], l.champs[1], o, d, longueur, t, duree, attente, capacite, e));
    }

    // Lit une ligne de la section [SERVICES]. Un service n'est pas un arc, il est juste rattaché à un point.
    // Entrée : l = la ligne lue dans le fichier
    // Sortie : rien
    private void lireService(LecteurSections.Ligne l) throws FormatFichierException {
        fichier.verifierNbChamps(l, 5, "idService;nom;idPoint;type;etat");
        Point p = point(l, 2);
        TypeService t = fichier.enumeration(l, 3, TypeService.class);
        Etat e = fichier.enumeration(l, 4, Etat.class);
        domaine.ajouterService(new Service(l.champs[0], l.champs[1], p, t, e));
    }

    // Récupère le point dont l'identifiant est dans un champ de la ligne.
    // Si le point n'existe pas (ex. P99), on lève une erreur : c'est le cas "référence inexistante".
    // Entrée : l = la ligne lue dans le fichier
    // Entrée : index = le numéro du champ qui contient l'identifiant du point
    // Sortie : le point trouvé
    private Point point(LecteurSections.Ligne l, int index) throws FormatFichierException {
        Point p = domaine.getPoint(l.champs[index]);
        if (p == null) {
            throw new FormatFichierException(fichier.getFichier(), l.numero, "point inexistant : " + l.champs[index]);
        }
        return p;
    }

    // Vérifications sur le domaine entier, une fois toutes les sections lues.
    // Entrée : d = le domaine construit
    // Sortie : rien
    // Erreur : lance FormatFichierException si le domaine est incohérent
    private void verifierCoherence(DomaineSkiable d) throws FormatFichierException {
        String f = fichier.getFichier();
        // un domaine sans point n'a pas de sens
        if (d.getPoints().isEmpty()) {
            throw new FormatFichierException(f, fichier.ligneSection("POINTS"), "le domaine ne contient aucun point");
        }
        // il faut au moins une entrée, sinon l'analyse d'accessibilité ne peut pas marcher
        if (d.getEntrees().isEmpty()) {
            throw new FormatFichierException(f, fichier.ligneSection("ENTREES"),
                    "le domaine doit avoir au moins une entrée (section [ENTREES] vide ou absente)");
        }
        // un même identifiant ne doit pas servir à la fois pour un point et pour une piste/remontée/service
        // (sinon on ne saurait pas de quoi on parle quand l'utilisateur tape "P1")
        Set<String> ids = new HashSet<>();
        for (Point p : d.getPoints()) {
            ids.add(p.getId());
        }
        for (String id : ids) {
            if (d.getElement(id) != null) {
                throw new FormatFichierException(f, 0, "identifiant utilisé à la fois pour un point et un élément : " + id);
            }
        }
    }
}
