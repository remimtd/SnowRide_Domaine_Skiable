package snowride;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import snowride.io.FormatFichierException;
import snowride.modele.algorithmes.AnalyseAccessibilite;
import snowride.modele.algorithmes.Criteres;
import snowride.modele.domaine.Borne;
import snowride.modele.domaine.DomaineSkiable;
import snowride.modele.domaine.Parametres;
import snowride.modele.domaine.Piste;
import snowride.modele.domaine.Point;
import snowride.modele.domaine.Remontee;
import snowride.modele.domaine.Service;
import snowride.modele.domaine.Zone;
import snowride.modele.enums.CritereOptimisation;
import snowride.modele.enums.Etat;
import snowride.modele.enums.Niveau;
import snowride.modele.enums.TypePiste;
import snowride.modele.enums.TypeRemontee;
import snowride.modele.enums.TypeService;
import snowride.modele.resultats.CircuitDamage;
import snowride.modele.resultats.IndicateurSaturation;
import snowride.modele.resultats.ResultatAccessibilite;
import snowride.modele.resultats.Trajet;
import snowride.modele.utilisateurs.Administrateur;
import snowride.modele.utilisateurs.Gestionnaire;
import snowride.modele.utilisateurs.Personnel;
import snowride.modele.utilisateurs.Usager;
import snowride.modele.utilisateurs.Utilisateur;

import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

// Livrable 4, partie 2 : tests unitaires (objets créés à la main).
// Source : plan de tests de notre rapport (livrable 4) + documentation JUnit 5
class TestsUnitairesTest {

    private final Parametres param = new Parametres();
    private final Zone z1 = new Zone("Z1", "Risoul 1850");
    private final Point p1 = new Point("P1", "Risoul 1850", 1850, z1);
    private final Point p2 = new Point("P2", "Peyrefolle", 2100, z1);
    private final Piste pi1 = new Piste("PI1", "Les Mélézets", p2, p1, 1800, 250, Niveau.VERTE, TypePiste.PISTE, Etat.OUVERT, param);
    private final Piste pi2 = new Piste("PI2", "La Forêt", p2, p1, 1500, 250, Niveau.BLEUE, TypePiste.PISTE, Etat.OUVERT, param);
    private final Remontee r1 = new Remontee("R1", "Télésiège", p1, p2, 1500, TypeRemontee.TELESIEGE, 300, 120, 2000, Etat.OUVERT);
    private final Service s1 = new Service("S1", "Sanitaires", p1, TypeService.SANITAIRES, Etat.OUVERT);

    // Construit à la main un petit domaine (2 points, 1 piste, 1 service), sans fichier.
    // Entrée : rien
    // Sortie : le domaine construit
    private DomaineSkiable domaineMain() {
        DomaineSkiable d = new DomaineSkiable("Test", param);
        d.ajouterZone(z1);
        d.ajouterPoint(p1);
        d.ajouterPoint(p2);
        d.ajouterTroncon(pi1);
        d.ajouterService(s1);
        d.ajouterEntree(p1);
        return d;
    }

    // Test TU-01 DomaineSkiable : ajout et récupération des sommets, éléments et entrées
    // Entrée : rien
    // Sortie : rien (le test réussit si toutes les vérifications assert... sont vraies)
    @Test
    @DisplayName("TU-01 DomaineSkiable : ajout et récupération des sommets, éléments et entrées")
    void tu01() {
        DomaineSkiable d = domaineMain();
        assertSame(p1, d.getPoint("P1"));
        assertSame(s1, d.getElement("S1"));
        assertTrue(p1.getSortants().isEmpty());
        assertTrue(p2.getSortants().contains(pi1)); // PI1 va de P2 vers P1
        assertEquals(List.of(p1), d.getEntrees());
        assertThrows(IllegalArgumentException.class, () -> d.ajouterPoint(new Point("P1", "doublon", 0, z1)));
    }

    // Test TU-02 Point : listes d'adjacence sortants / entrants
    // Entrée : rien
    // Sortie : rien (le test réussit si toutes les vérifications assert... sont vraies)
    @Test
    @DisplayName("TU-02 Point : listes d'adjacence sortants / entrants")
    void tu02() {
        domaineMain();
        assertEquals(List.of(pi1), p2.getSortants());
        assertEquals(0, p2.getEntrants().size());
        assertEquals(0, p1.getSortants().size());
        assertEquals(List.of(pi1), p1.getEntrants());
    }

    // Test TU-03 Zone, Service, Borne : rattachement aux sommets
    // Entrée : rien
    // Sortie : rien (le test réussit si toutes les vérifications assert... sont vraies)
    @Test
    @DisplayName("TU-03 Zone, Service, Borne : rattachement aux sommets")
    void tu03() {
        Borne b1 = new Borne("B1", p1);
        assertSame(p1, s1.getPoint());
        assertSame(p1, b1.getPoint());
        assertSame(z1, p1.getZone());
        assertEquals(TypeService.SANITAIRES, s1.getType());
    }

    // Test TU-04 ElementDomaine : changement d'état (pistes, remontées, services)
    // Entrée : rien
    // Sortie : rien (le test réussit si toutes les vérifications assert... sont vraies)
    @Test
    @DisplayName("TU-04 ElementDomaine : changement d'état (pistes, remontées, services)")
    void tu04() {
        for (var e : Arrays.asList(pi1, r1, s1)) {
            assertTrue(e.estOuvert());
            e.fermer();
            assertFalse(e.estOuvert());
            assertEquals(Etat.FERME, e.getEtat());
            e.ouvrir();
            assertTrue(e.estOuvert());
        }
    }

    // Test TU-05 Piste + Parametres : getPoids selon le critère et la vitesse du niveau
    // Entrée : rien
    // Sortie : rien (le test réussit si toutes les vérifications assert... sont vraies)
    @Test
    @DisplayName("TU-05 Piste + Parametres : getPoids selon le critère et la vitesse du niveau")
    void tu05() {
        assertEquals(432, pi1.getPoids(CritereOptimisation.DUREE), 1e-6);
        assertEquals(1800, pi1.getPoids(CritereOptimisation.DISTANCE), 1e-6);
        assertEquals(270, pi2.getPoids(CritereOptimisation.DUREE), 1e-6);
        assertEquals(1500, pi2.getPoids(CritereOptimisation.DISTANCE), 1e-6);
        assertEquals(0, pi1.getPoids(CritereOptimisation.NB_REMONTEES), 1e-6);
    }

    // Test TU-06 Remontee : getPoids et gestion de la capacité
    // Entrée : rien
    // Sortie : rien (le test réussit si toutes les vérifications assert... sont vraies)
    @Test
    @DisplayName("TU-06 Remontee : getPoids et gestion de la capacité")
    void tu06() {
        assertEquals(420, r1.getPoids(CritereOptimisation.DUREE), 1e-6);
        assertEquals(1, r1.getPoids(CritereOptimisation.NB_REMONTEES), 1e-6);
        assertEquals(2000, r1.getCapacite());
        r1.setCapacite(2400);
        assertEquals(2400, r1.getCapacite());
        assertThrows(IllegalArgumentException.class, () -> r1.setCapacite(-1));
    }

    // Test TU-07 Criteres : filtrage par état, niveau et type de remontée
    // Entrée : rien
    // Sortie : rien (le test réussit si toutes les vérifications assert... sont vraies)
    @Test
    @DisplayName("TU-07 Criteres : filtrage par état, niveau et type de remontée")
    void tu07() {
        Criteres c = new Criteres().setNiveaux(EnumSet.of(Niveau.VERTE));
        assertTrue(c.autorise(pi1));
        pi1.fermer();
        assertFalse(c.autorise(pi1));
        assertFalse(c.autorise(pi2)); // bleue
        assertTrue(c.autorise(r1));   // type non filtré
        c.setTypesRemontees(EnumSet.of(TypeRemontee.TELESKI));
        assertFalse(c.autorise(r1));
    }

    // Test TU-08 Trajet : durée, distance, nombre de descentes et remontées
    // Entrée : rien
    // Sortie : rien (le test réussit si toutes les vérifications assert... sont vraies)
    @Test
    @DisplayName("TU-08 Trajet : durée, distance, nombre de descentes et remontées")
    void tu08() {
        Trajet t1 = new Trajet(p2, List.of(pi2));
        assertEquals(270, t1.getDureeTotale(), 1e-6);
        assertEquals(1500, t1.getDistanceTotale(), 1e-6);
        assertEquals(1, t1.getNbDescentes());
        assertEquals(0, t1.getNbRemontees());
        Trajet t2 = new Trajet(p1, List.of(r1, pi2));
        assertEquals(690, t2.getDureeTotale(), 1e-6);
        assertEquals(1, t2.getNbDescentes());
        assertEquals(1, t2.getNbRemontees()); // correction du plan : R1 est une remontée
        assertTrue(t2.estBoucle());
    }

    // Test TU-09 ResultatAccessibilite, CircuitDamage, IndicateurSaturation : lecture des valeurs
    // Entrée : rien
    // Sortie : rien (le test réussit si toutes les vérifications assert... sont vraies)
    @Test
    @DisplayName("TU-09 ResultatAccessibilite, CircuitDamage, IndicateurSaturation : lecture des valeurs")
    void tu09() {
        DomaineSkiable d = Jeux.risoul();
        ResultatAccessibilite r = new AnalyseAccessibilite()
                .simulerFermeture(d, Collections.singletonList(Jeux.t(d, "PI8")));
        assertEquals(Set.of(Jeux.p(d, "P6")), r.getInaccessibles());
        assertEquals(Set.of("Z3"), r.getZonesTouchees().stream().map(Zone::getId).collect(Collectors.toSet()));

        CircuitDamage c = new CircuitDamage(p1, List.of(pi2), List.of(r1, pi2));
        assertEquals(List.of(pi2), c.getOrdre());
        assertEquals(3000, c.getDistanceTotale(), 1e-6);

        IndicateurSaturation i = new IndicateurSaturation(r1, 0.5, 2500, false);
        assertEquals(1.25, i.getTauxSaturation(), 1e-9);
        assertTrue(i.estSaturee());
        assertTrue(i.estGoulot());
    }

    // Test TU-10 Utilisateurs : hiérarchie et authentification verifierMDP
    // Entrée : rien
    // Sortie : rien (le test réussit si toutes les vérifications assert... sont vraies)
    @Test
    @DisplayName("TU-10 Utilisateurs : hiérarchie et authentification verifierMDP")
    void tu10() {
        Personnel g = new Gestionnaire("gestion", "gest123");
        Personnel a = new Administrateur("admin", "admin123");
        Utilisateur u = new Usager();
        assertTrue(g.verifierMDP("gest123"));
        assertFalse(g.verifierMDP("faux"));
        assertTrue(a instanceof Utilisateur);
        assertEquals("USAGER", u.getRole());
        assertEquals("GESTIONNAIRE", g.getRole());
    }

    // Test TU-11 FormatFichierException : conservation du fichier, de la ligne et du motif
    // Entrée : rien
    // Sortie : rien (le test réussit si toutes les vérifications assert... sont vraies)
    @Test
    @DisplayName("TU-11 FormatFichierException : conservation du fichier, de la ligne et du motif")
    void tu11() {
        FormatFichierException e = new FormatFichierException("test_erreur_format.txt", 18, "champ manquant");
        assertEquals("test_erreur_format.txt", e.getFichier());
        assertEquals(18, e.getLigne());
        assertEquals("champ manquant", e.getMessage());
        assertTrue(e.getMessageComplet().contains("ligne 18"));
    }
}
