package snowride.modele.domaine;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Le domaine skiable, modélisé par un multigraphe orienté pondéré :
// - les sommets sont les Point ;
// - les arcs sont les Troncon (Piste ou Remontee).
// "Multigraphe" car il peut y avoir plusieurs tronçons entre les deux mêmes points
// (ex. deux pistes qui partent du même endroit et arrivent au même endroit).
// On range tout dans des LinkedHashMap : on retrouve un élément par son identifiant en O(1),
// et on garde l'ordre d'ajout (pratique pour l'affichage).
// Les listes d'adjacence (tronçons sortants / entrants) sont stockées dans chaque Point.
// Source : diagramme de classes de notre rapport + cours de POO Java (héritage, encapsulation)
public class DomaineSkiable {
    private final String nom;
    private final Parametres parametres;
    private final Map<String, Point> points = new LinkedHashMap<>();
    // pistes, remontées et services ensemble : ils partagent le même espace d'identifiants
    private final Map<String, ElementDomaine> elements = new LinkedHashMap<>();
    private final Map<String, Zone> zones = new LinkedHashMap<>();
    private final Map<String, Borne> bornes = new LinkedHashMap<>();
    private final List<Point> entrees = new ArrayList<>();
    private String fichierSource; // fichier d'où le domaine a été chargé (pour pouvoir le resauvegarder)

    // Crée un domaine vide.
    // Entrée : nom = le nom du domaine
    // Entrée : parametres = les paramètres globaux (vitesses...)
    // Sortie : rien (constructeur : il crée l'objet)
    public DomaineSkiable(String nom, Parametres parametres) {
        this.nom = nom;
        this.parametres = parametres;
    }

    // ------------------------------------------------------------------ ajout

    // Ajoute une zone.
    // Entrée : z = la zone à ajouter
    // Sortie : rien
    // Erreur : lance IllegalArgumentException si l'identifiant existe déjà
    public void ajouterZone(Zone z) {
        if (zones.containsKey(z.getId())) {
            throw new IllegalArgumentException("Zone en double : " + z.getId());
        }
        zones.put(z.getId(), z);
    }

    // Ajoute un point (un sommet du graphe).
    // Entrée : p = le point à ajouter
    // Sortie : rien
    // Erreur : lance IllegalArgumentException si l'identifiant existe déjà
    public void ajouterPoint(Point p) {
        if (points.containsKey(p.getId())) {
            throw new IllegalArgumentException("Point en double : " + p.getId());
        }
        points.put(p.getId(), p);
    }

    // Ajoute un arc au graphe et met à jour les listes d'adjacence
    // (sortants du point de départ, entrants du point d'arrivée).
    // Entrée : t = le tronçon à ajouter
    // Sortie : rien
    // Erreur : lance IllegalArgumentException si l'identifiant existe déjà ou si un point est inconnu
    public void ajouterTroncon(Troncon t) {
        verifierIdLibre(t.getId());
        // on vérifie que les deux extrémités sont bien des points de CE domaine
        // (avec != on compare les objets eux-mêmes, pas juste les identifiants)
        if (t.getOrigine() == null || t.getDestination() == null
                || points.get(t.getOrigine().getId()) != t.getOrigine()
                || points.get(t.getDestination().getId()) != t.getDestination()) {
            throw new IllegalArgumentException("Le tronçon " + t.getId() + " référence un point inconnu");
        }
        elements.put(t.getId(), t);
        // on branche l'arc dans le graphe : il part de l'origine et arrive à la destination
        t.getOrigine().ajouterSortant(t);
        t.getDestination().ajouterEntrant(t);
    }

    // Ajoute un service (restaurant, secours...). Ce n'est pas un arc du graphe.
    // Entrée : s = le service à ajouter
    // Sortie : rien
    // Erreur : lance IllegalArgumentException si l'identifiant existe déjà
    public void ajouterService(Service s) {
        verifierIdLibre(s.getId());
        elements.put(s.getId(), s);
    }

    // Ajoute une borne.
    // Entrée : b = la borne à ajouter
    // Sortie : rien
    // Erreur : lance IllegalArgumentException si l'identifiant existe déjà
    public void ajouterBorne(Borne b) {
        if (bornes.containsKey(b.getId())) {
            throw new IllegalArgumentException("Borne en double : " + b.getId());
        }
        bornes.put(b.getId(), b);
    }

    // Déclare un point comme entrée du domaine (front de neige, parking...).
    // Entrée : p = le point d'entrée
    // Sortie : rien
    public void ajouterEntree(Point p) {
        // on évite d'ajouter deux fois la même entrée
        if (!entrees.contains(p)) {
            entrees.add(p);
        }
    }

    // Lève une exception si un élément a déjà cet identifiant.
    // Entrée : id = l'identifiant
    // Sortie : rien
    private void verifierIdLibre(String id) {
        if (elements.containsKey(id)) {
            throw new IllegalArgumentException("Identifiant en double : " + id);
        }
    }

    // ------------------------------------------------------------- consultation

    // Cherche un point par son identifiant.
    // Entrée : id = l'identifiant
    // Sortie : le point, ou null s'il n'existe pas
    public Point getPoint(String id) {
        // trim() enlève les espaces autour (utile quand l'id vient d'une saisie clavier)
        return id == null ? null : points.get(id.trim());
    }

    // Cherche un élément (piste, remontée ou service) par son identifiant.
    // Entrée : id = l'identifiant
    // Sortie : l'élément, ou null s'il n'existe pas
    public ElementDomaine getElement(String id) {
        return id == null ? null : elements.get(id.trim());
    }

    // Cherche une zone par son identifiant.
    // Entrée : id = l'identifiant
    // Sortie : la zone, ou null
    public Zone getZone(String id) {
        return zones.get(id);
    }

    // Renvoie les points d'entrée du domaine.
    // Entrée : rien
    // Sortie : les points d'entrée (liste non modifiable)
    public List<Point> getEntrees() {
        // unmodifiable : on ne peut pas modifier le domaine de l'extérieur sans passer par les méthodes ajouter...
        return Collections.unmodifiableList(entrees);
    }

    // Renvoie tous les points.
    // Entrée : rien
    // Sortie : tous les points (non modifiable)
    public Collection<Point> getPoints() {
        return Collections.unmodifiableCollection(points.values());
    }

    // Renvoie tous les éléments (pistes, remontées, services).
    // Entrée : rien
    // Sortie : tous les éléments (non modifiable)
    public Collection<ElementDomaine> getElements() {
        return Collections.unmodifiableCollection(elements.values());
    }

    // Renvoie toutes les zones.
    // Entrée : rien
    // Sortie : toutes les zones (non modifiable)
    public Collection<Zone> getZones() {
        return Collections.unmodifiableCollection(zones.values());
    }

    // Renvoie toutes les bornes.
    // Entrée : rien
    // Sortie : toutes les bornes (non modifiable)
    public Collection<Borne> getBornes() {
        return Collections.unmodifiableCollection(bornes.values());
    }

    // Cherche une borne par son identifiant.
    // Entrée : id = l'identifiant
    // Sortie : la borne, ou null
    public Borne getBorne(String id) {
        return bornes.get(id);
    }

    // Renvoie tous les arcs du graphe (pistes + remontées).
    // Entrée : rien
    // Sortie : la liste des tronçons
    public List<Troncon> getTroncons() {
        // on filtre les éléments pour ne garder que les tronçons (pas les services)
        List<Troncon> l = new ArrayList<>();
        for (ElementDomaine e : elements.values()) {
            if (e instanceof Troncon) {
                l.add((Troncon) e);
            }
        }
        return l;
    }

    // Renvoie toutes les pistes.
    // Entrée : rien
    // Sortie : la liste des pistes
    public List<Piste> getPistes() {
        List<Piste> l = new ArrayList<>();
        for (ElementDomaine e : elements.values()) {
            if (e instanceof Piste) {
                l.add((Piste) e);
            }
        }
        return l;
    }

    // Renvoie toutes les remontées.
    // Entrée : rien
    // Sortie : la liste des remontées
    public List<Remontee> getRemontees() {
        List<Remontee> l = new ArrayList<>();
        for (ElementDomaine e : elements.values()) {
            if (e instanceof Remontee) {
                l.add((Remontee) e);
            }
        }
        return l;
    }

    // Renvoie tous les services.
    // Entrée : rien
    // Sortie : la liste des services
    public List<Service> getServices() {
        List<Service> l = new ArrayList<>();
        for (ElementDomaine e : elements.values()) {
            if (e instanceof Service) {
                l.add((Service) e);
            }
        }
        return l;
    }

    // Renvoie le nom du domaine.
    // Entrée : rien
    // Sortie : le nom
    public String getNom() {
        return nom;
    }

    // Renvoie les paramètres globaux.
    // Entrée : rien
    // Sortie : les paramètres
    public Parametres getParametres() {
        return parametres;
    }

    // Renvoie le chemin du fichier d'origine.
    // Entrée : rien
    // Sortie : le chemin du fichier (peut être null)
    public String getFichierSource() {
        return fichierSource;
    }

    // Change le chemin du fichier d'origine.
    // Entrée : fichierSource = le chemin du fichier
    // Sortie : rien
    public void setFichierSource(String fichierSource) {
        this.fichierSource = fichierSource;
    }

    // Renvoie un résumé du domaine (nombre de points, pistes, remontées, services, zones, bornes).
    // Entrée : rien
    // Sortie : le résumé sur une ligne
    public String resume() {
        return String.format("%s : %d points, %d pistes, %d remontées, %d services, %d zones, %d bornes",
                nom, points.size(), getPistes().size(), getRemontees().size(), getServices().size(),
                zones.size(), bornes.size());
    }

    // Affiche simplement le nom du domaine.
    // Entrée : rien
    // Sortie : le texte
    @Override
    public String toString() {
        return nom;
    }
}
