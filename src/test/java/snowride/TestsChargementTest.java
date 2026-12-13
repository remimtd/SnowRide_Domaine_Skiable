package snowride;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import snowride.io.ChargeurComptes;
import snowride.io.ChargeurDomaine;
import snowride.io.ChargeurParametres;
import snowride.io.FormatFichierException;
import snowride.io.SauvegardeDomaine;
import snowride.modele.domaine.DomaineSkiable;
import snowride.modele.domaine.Parametres;
import snowride.modele.enums.Niveau;
import snowride.modele.utilisateurs.Personnel;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

// Livrable 4, partie 3 : chargement, validation et sauvegarde (package io).
// Source : plan de tests de notre rapport (livrable 4) + documentation JUnit 5
class TestsChargementTest {

    @TempDir
    Path tmp;

    // Vérifie que le chargement du fichier lance bien une FormatFichierException.
    // Entrée : chemin = le fichier à charger
    // Sortie : l'exception lancée (pour vérifier son message)
    private FormatFichierException rejet(String chemin) {
        return assertThrows(FormatFichierException.class, () -> new ChargeurDomaine(new Parametres()).charger(chemin));
    }

    // Fichier valide minimal dans lequel on injecte une ligne de piste.
    // Entrée : lignePiste = la ligne de piste à tester
    // Sortie : le chemin du fichier créé
    private String fichierAvecPiste(String lignePiste) throws IOException {
        String contenu = "[DOMAINE]\nX\n[ZONES]\nZ1;Z\n[POINTS]\nP1;Bas;1500;Z1\nP2;Haut;2000;Z1\n[ENTREES]\nP1\n"
                + "[PISTES]\nPI1;Ok;P2;P1;1000;500;BLEUE;PISTE;OUVERT\n" + lignePiste + "\n";
        Path f = tmp.resolve("f" + System.nanoTime() + ".txt");
        Files.writeString(f, contenu, StandardCharsets.UTF_8);
        return f.toString();
    }

    // Test TIO-01 ChargeurParametres : vitesses par niveau
    // Entrée : rien
    // Sortie : rien (le test réussit si toutes les vérifications assert... sont vraies)
    @Test
    @DisplayName("TIO-01 ChargeurParametres : vitesses par niveau")
    void tio01() throws Exception {
        Parametres p = new ChargeurParametres().charger("donnees/parametres.txt");
        assertEquals(20.0, p.getVitesse(Niveau.BLEUE));
        assertEquals(4, p.getNbNiveaux());
        assertEquals(3000, p.getFrequentation());
    }

    // Test TIO-02 ChargeurComptes : comptes du personnel
    // Entrée : rien
    // Sortie : rien (le test réussit si toutes les vérifications assert... sont vraies)
    @Test
    @DisplayName("TIO-02 ChargeurComptes : comptes du personnel")
    void tio02() throws Exception {
        List<Personnel> l = new ChargeurComptes().charger("donnees/comptes.txt");
        assertEquals(2, l.size());
        assertTrue(l.get(0).verifierMDP("admin123"));
        assertFalse(l.get(1).verifierMDP("mauvais"));
    }

    // Test TIO-03 ChargeurDomaine : chargement de foret_blanche_risoul.txt
    // Entrée : rien
    // Sortie : rien (le test réussit si toutes les vérifications assert... sont vraies)
    @Test
    @DisplayName("TIO-03 ChargeurDomaine : chargement de foret_blanche_risoul.txt")
    void tio03() {
        DomaineSkiable d = Jeux.risoul();
        assertEquals(6, d.getPoints().size());
        assertEquals(9, d.getPistes().size());
        assertEquals(5, d.getRemontees().size());
        assertEquals(4, d.getServices().size());
        assertEquals(3, d.getZones().size());
        assertEquals(3, d.getBornes().size());
        assertEquals(4, Jeux.p(d, "P2").getSortants().size()); // PI1, PI2, R2, R3
        assertEquals(3, Jeux.p(d, "P1").getEntrants().size()); // PI1, PI2, PI4
    }

    // Test TIO-04 ChargeurDomaine : rejet d'un identifiant inexistant (P99)
    // Entrée : rien
    // Sortie : rien (le test réussit si toutes les vérifications assert... sont vraies)
    @Test
    @DisplayName("TIO-04 ChargeurDomaine : rejet d'un identifiant inexistant (P99)")
    void tio04() {
        FormatFichierException e = rejet(Jeux.ERR_REF);
        assertEquals(18, e.getLigne());
        assertTrue(e.getMessage().contains("P99"));
    }

    // Test TIO-05 ChargeurDomaine : rejet d'erreurs de format et de valeurs
    // Entrée : rien
    // Sortie : rien (le test réussit si toutes les vérifications assert... sont vraies)
    @Test
    @DisplayName("TIO-05 ChargeurDomaine : rejet d'erreurs de format et de valeurs")
    void tio05() throws Exception {
        FormatFichierException e = rejet(Jeux.ERR_FORMAT);
        assertEquals(Jeux.ERR_FORMAT, e.getFichier());
        assertTrue(e.getMessage().contains("nombre de champs"));
        assertTrue(rejet(fichierAvecPiste("PI2;Neg;P2;P1;-200;500;ROUGE;PISTE;OUVERT")).getMessage().contains("positif"));
        assertTrue(rejet(fichierAvecPiste("PI1;Doublon;P2;P1;800;500;ROUGE;PISTE;OUVERT")).getMessage().contains("double"));
        assertTrue(rejet(fichierAvecPiste("PI2;Niv;P2;P1;800;500;VIOLETTE;PISTE;OUVERT")).getMessage().contains("Niveau"));
        assertTrue(rejet(fichierAvecPiste("PI2;Monte;P1;P2;800;500;ROUGE;PISTE;OUVERT")).getMessage().contains("descendre"));
    }

    // Test TIO-06 SauvegardeDomaine : sauvegarde puis rechargement conservent l'état
    // Entrée : rien
    // Sortie : rien (le test réussit si toutes les vérifications assert... sont vraies)
    @Test
    @DisplayName("TIO-06 SauvegardeDomaine : sauvegarde puis rechargement conservent l'état")
    void tio06() throws Exception {
        DomaineSkiable d = Jeux.charger(Jeux.MINI);
        Jeux.fermer(d, "PI1");
        String f = tmp.resolve("sauvegarde.txt").toString();
        new SauvegardeDomaine().sauvegarder(d, f);
        DomaineSkiable relu = new ChargeurDomaine(new Parametres()).charger(f);
        assertFalse(relu.getElement("PI1").estOuvert());
        assertTrue(relu.getElement("PI2").estOuvert());
        assertEquals(d.resume(), relu.resume());
    }
}
