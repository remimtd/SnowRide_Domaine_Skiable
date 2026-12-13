package snowride;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import snowride.modele.algorithmes.AnalyseAccessibilite;
import snowride.modele.algorithmes.AnalyseSaturation;
import snowride.modele.algorithmes.Criteres;
import snowride.modele.algorithmes.Dijkstra;
import snowride.modele.algorithmes.FlotMaximal;
import snowride.modele.algorithmes.PostierChinois;
import snowride.modele.algorithmes.RechercheParcours;
import snowride.modele.domaine.DomaineSkiable;
import snowride.modele.domaine.Piste;
import snowride.modele.domaine.Remontee;
import snowride.modele.enums.CritereOptimisation;
import snowride.modele.enums.Niveau;
import snowride.modele.resultats.CircuitDamage;
import snowride.modele.resultats.IndicateurSaturation;
import snowride.modele.resultats.ResultatAccessibilite;
import snowride.modele.resultats.Trajet;

import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static snowride.Jeux.p;
import static snowride.Jeux.t;

// Livrable 4, partie 4 : algorithmes de graphes, comparés aux calculs manuels.
// Source : plan de tests de notre rapport (livrable 4) + documentation JUnit 5
class TestsAlgorithmesTest {

    private final Dijkstra dijkstra = new Dijkstra();

    // Test TA-01 Dijkstra : P2 → P1, critère DUREE, tous niveaux = PI2 (270 s)
    // Entrée : rien
    // Sortie : rien (le test réussit si toutes les vérifications assert... sont vraies)
    @Test
    @DisplayName("TA-01 Dijkstra : P2 → P1, critère DUREE, tous niveaux = PI2 (270 s)")
    void ta01() {
        DomaineSkiable d = Jeux.risoul();
        Trajet tr = dijkstra.plusCourtChemin(d, p(d, "P2"), p(d, "P1"), new Criteres()).orElseThrow();
        assertEquals("PI2", tr.getResumeEtapes());
        assertEquals(270, tr.getDureeTotale(), 1e-6);
    }

    // Test TA-02 Dijkstra : filtre VERTE uniquement = PI1 (432 s)
    // Entrée : rien
    // Sortie : rien (le test réussit si toutes les vérifications assert... sont vraies)
    @Test
    @DisplayName("TA-02 Dijkstra : filtre VERTE uniquement = PI1 (432 s)")
    void ta02() {
        DomaineSkiable d = Jeux.risoul();
        Criteres c = new Criteres().setNiveaux(EnumSet.of(Niveau.VERTE));
        Trajet tr = dijkstra.plusCourtChemin(d, p(d, "P2"), p(d, "P1"), c).orElseThrow();
        assertEquals("PI1", tr.getResumeEtapes());
        assertEquals(432, tr.getDureeTotale(), 1e-6);
    }

    // Test TA-01b Dijkstra (test_mini) : DUREE → PI3 360 s ; DISTANCE → PI1+PI2 1900 m
    // Entrée : rien
    // Sortie : rien (le test réussit si toutes les vérifications assert... sont vraies)
    @Test
    @DisplayName("TA-01b Dijkstra (test_mini) : DUREE → PI3 360 s ; DISTANCE → PI1+PI2 1900 m")
    void ta01b() {
        DomaineSkiable d = Jeux.charger(Jeux.MINI);
        Trajet duree = dijkstra.plusCourtChemin(d, p(d, "P3"), p(d, "P1"), new Criteres()).orElseThrow();
        assertEquals("PI3", duree.getResumeEtapes());
        assertEquals(360, duree.getDureeTotale(), 1e-6);
        Trajet dist = dijkstra.plusCourtChemin(d, p(d, "P3"), p(d, "P1"),
                new Criteres().setAOptimiser(CritereOptimisation.DISTANCE)).orElseThrow();
        assertEquals("PI1 → PI2", dist.getResumeEtapes());
        assertEquals(1900, dist.getDistanceTotale(), 1e-6);
    }

    // Test TA-01c Dijkstra (multigraphe) : choisit le bon arc parallèle
    // Entrée : rien
    // Sortie : rien (le test réussit si toutes les vérifications assert... sont vraies)
    @Test
    @DisplayName("TA-01c Dijkstra (multigraphe) : choisit le bon arc parallèle")
    void ta01c() {
        DomaineSkiable d = Jeux.charger(Jeux.MULTI);
        Trajet tr = dijkstra.plusCourtChemin(d, p(d, "A2"), p(d, "A1"), new Criteres()).orElseThrow();
        assertEquals("PI2", tr.getResumeEtapes()); // rouge 1000 m (144 s) < verte 1500 m (360 s)
        Trajet verte = dijkstra.plusCourtChemin(d, p(d, "A2"), p(d, "A1"),
                new Criteres().setNiveaux(EnumSet.of(Niveau.VERTE))).orElseThrow();
        assertEquals("PI1", verte.getResumeEtapes());
    }

    // Test TA-03 RechercheParcours : boucle depuis P1, ≥ 1 descente, max 15 min = R1 + PI2 (690 s)
    // Entrée : rien
    // Sortie : rien (le test réussit si toutes les vérifications assert... sont vraies)
    @Test
    @DisplayName("TA-03 RechercheParcours : boucle depuis P1, ≥ 1 descente, max 15 min = R1 + PI2 (690 s)")
    void ta03() {
        DomaineSkiable d = Jeux.risoul();
        RechercheParcours rp = new RechercheParcours();
        Optional<Trajet> best = rp.chercher(d, p(d, "P1"), new Criteres().setDureeMax(900), true, 1);
        assertEquals("R1 → PI2", best.orElseThrow().getResumeEtapes());
        assertEquals(690, best.get().getDureeTotale(), 1e-6);
        assertEquals(2, rp.getSolutions().size()); // R1+PI2 (690 s) et R1+PI1 (852 s)
        assertEquals(852, rp.getSolutions().get(1).getDureeTotale(), 1e-6);
    }

    // Test TA-03b RechercheParcours (multigraphe et cycles) : boucles avec arcs parallèles
    // Entrée : rien
    // Sortie : rien (le test réussit si toutes les vérifications assert... sont vraies)
    @Test
    @DisplayName("TA-03b RechercheParcours (multigraphe et cycles) : boucles avec arcs parallèles")
    void ta03b() {
        DomaineSkiable d = Jeux.charger(Jeux.MULTI);
        RechercheParcours rp = new RechercheParcours();
        Trajet best = rp.chercher(d, p(d, "A1"), new Criteres().setDureeMax(3600), true, 2).orElseThrow();
        assertTrue(best.estBoucle());
        assertTrue(best.getNbDescentes() >= 2);
        assertTrue(best.getDureeTotale() <= 3600);
        // chaque tronçon n'apparaît qu'une fois dans un parcours
        for (Trajet s : rp.getSolutions()) {
            assertEquals(s.getEtapes().size(), Set.copyOf(s.getEtapes()).size());
        }
    }

    // Test TA-04 AnalyseAccessibilite : fermeture de PI8 → P6 inaccessible
    // Entrée : rien
    // Sortie : rien (le test réussit si toutes les vérifications assert... sont vraies)
    @Test
    @DisplayName("TA-04 AnalyseAccessibilite : fermeture de PI8 → P6 inaccessible")
    void ta04() {
        DomaineSkiable d = Jeux.risoul();
        ResultatAccessibilite r = new AnalyseAccessibilite().simulerFermeture(d, List.of(t(d, "PI8")));
        assertEquals(Set.of(p(d, "P6")), r.getInaccessibles());
        assertTrue(t(d, "PI8").estOuvert()); // simulation sans effet sur l'état réel
        assertTrue(r.getInutilisables().contains(t(d, "R5")));
    }

    // Test TA-04b AnalyseAccessibilite (cas limites) : point piège quand R3 est fermée
    // Entrée : rien
    // Sortie : rien (le test réussit si toutes les vérifications assert... sont vraies)
    @Test
    @DisplayName("TA-04b AnalyseAccessibilite (cas limites) : point piège quand R3 est fermée")
    void ta04b() {
        DomaineSkiable d = Jeux.charger(Jeux.LIMITE);
        ResultatAccessibilite r = new AnalyseAccessibilite().simulerFermeture(d, List.of(t(d, "R3")));
        assertTrue(r.getInaccessibles().isEmpty());
        assertEquals(Set.of(p(d, "C3"), p(d, "C4")), r.getPieges());
        ResultatAccessibilite r2 = new AnalyseAccessibilite().simulerFermeture(d, List.of(t(d, "PI2")));
        assertEquals(Set.of(p(d, "C4")), r2.getInaccessibles());
    }

    // Test TA-05 PostierChinois (entretien) : tournée PI1, PI2 depuis P1 par plus proche voisin
    // Entrée : rien
    // Sortie : rien (le test réussit si toutes les vérifications assert... sont vraies)
    @Test
    @DisplayName("TA-05 PostierChinois (entretien) : tournée PI1, PI2 depuis P1 par plus proche voisin")
    void ta05() {
        DomaineSkiable d = Jeux.risoul();
        Piste pi1 = (Piste) t(d, "PI1");
        Piste pi2 = (Piste) t(d, "PI2");
        CircuitDamage c = new PostierChinois().calculerCircuit(d, p(d, "P1"), List.of(pi1, pi2));
        assertEquals(List.of(pi1, pi2), c.getOrdre());
        // R1 (420) + PI1 (432) + R1 (420) + PI2 (270) = 1542 s ; 1500+1800+1500+1500 = 6300 m
        assertEquals(1542, c.getDureeTotale(), 1e-6);
        assertEquals(6300, c.getDistanceTotale(), 1e-6);
        assertSame(p(d, "P1"), c.getEtapes().get(c.getEtapes().size() - 1).getDestination());
    }

    // Test TA-06 FlotMaximal et AnalyseSaturation : flot P1 → P4 = 1800 pers/h, goulot R3
    // Entrée : rien
    // Sortie : rien (le test réussit si toutes les vérifications assert... sont vraies)
    @Test
    @DisplayName("TA-06 FlotMaximal et AnalyseSaturation : flot P1 → P4 = 1800 pers/h, goulot R3")
    void ta06() {
        DomaineSkiable d = Jeux.risoul();
        FlotMaximal f = new FlotMaximal();
        assertEquals(1800, f.calculer(d, p(d, "P1"), p(d, "P4")), 1e-6);
        assertEquals(List.of(t(d, "R3")), f.getCoupeMinimale());

        AnalyseSaturation a = new AnalyseSaturation();
        List<IndicateurSaturation> l = a.indicateurs(d);
        assertEquals(5, l.size());
        IndicateurSaturation r3 = l.stream().filter(i -> i.getRemontee().getId().equals("R3")).findFirst().orElseThrow();
        assertTrue(r3.estDansCoupeMinimale());

        // simulation : la capacité réelle n'est pas modifiée
        Remontee r3r = (Remontee) t(d, "R3");
        a.simulerCapacite(d, r3r, 3000);
        assertEquals(1800, r3r.getCapacite());
    }
}
