package snowride.app.pages;

import snowride.app.Confirmation;
import snowride.app.FenetreApp;
import snowride.app.Page;
import snowride.app.ui.Carte;
import snowride.app.ui.Interrupteur;
import snowride.app.ui.Theme;
import snowride.app.ui.Toast;
import snowride.modele.algorithmes.AnalyseAccessibilite;
import snowride.modele.domaine.ElementDomaine;
import snowride.modele.domaine.Point;
import snowride.modele.domaine.Troncon;
import snowride.modele.resultats.ResultatAccessibilite;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Page « États du domaine » (UC3, gestionnaire) : un interrupteur par piste, remontée et
// service. Fermer un tronçon qui isole des points demande une confirmation (UC4).
// Le changement est immédiatement visible sur toutes les autres pages.
// Source : interface générée avec l'aide de l'IA Claude (Anthropic), à partir de la documentation Java Swing (Oracle)
public class PageEtats extends Page {
    private static final long serialVersionUID = 1L;
    private final JPanel liste = new JPanel();
    private final transient Map<ElementDomaine, LigneElement> lignes = new LinkedHashMap<>();
    private final transient Map<ElementDomaine, Interrupteur> interrupteurs = new LinkedHashMap<>();
    private final JLabel resume = Theme.label(" ", Theme.NORMAL, 12.5f, Theme.TEXTE_2);
    private final transient AnalyseAccessibilite accessibilite = new AnalyseAccessibilite();
    private transient ElementDomaine selection;

    // Crée la page.
    // Entrée : app = fenêtre principale
    // Sortie : rien (constructeur : il crée l'objet)
    public PageEtats(FenetreApp app) {
        super(app);
        liste.setOpaque(false);
        liste.setLayout(new BoxLayout(liste, BoxLayout.Y_AXIS));
        Carte c = new Carte();
        c.add(colonne(0, Theme.titre("Ouvertures et fermetures"), espace(4), resume, espace(10), liste));
        add(c, BorderLayout.NORTH);
    }

    // Renvoie le titre affiché dans la barre du haut.
    // Entrée : rien
    // Sortie : le titre
    @Override
    public String titre() {
        return "États du domaine";
    }

    // Renvoie le sous-titre affiché sous le titre.
    // Entrée : rien
    // Sortie : le sous-titre
    @Override
    public String sousTitre() {
        return "Ouvrez ou fermez les pistes, remontées et services";
    }

    // Appelée quand le domaine actif est remplacé.
    // Entrée : rien
    // Sortie : rien
    @Override
    public void domaineChange() {
        liste.removeAll();
        lignes.clear();
        interrupteurs.clear();
        if (domaine() == null) {
            return;
        }
        section("Pistes", new ArrayList<>(domaine().getPistes()));
        section("Remontées", new ArrayList<>(domaine().getRemontees()));
        section("Services", new ArrayList<>(domaine().getServices()));
        majResume();
        liste.revalidate();
    }

    // Ajoute à la liste un titre et une ligne par élément (ex. toutes les pistes).
    // Entrée : titre = le titre
    // Entrée : elements = les éléments de la section
    // Sortie : rien
    private void section(String titre, List<ElementDomaine> elements) {
        if (elements.isEmpty()) {
            return;
        }
        JLabel l = Theme.rubrique(titre + " (" + elements.size() + ")");
        l.setBorder(BorderFactory.createEmptyBorder(14, 4, 6, 0));
        l.setAlignmentX(LEFT_ALIGNMENT);
        liste.add(l);
        for (ElementDomaine e : elements) {
            Interrupteur i = new Interrupteur(e.estOuvert());
            LigneElement ligne = new LigneElement(e, i, () -> selectionner(e));
            i.addActionListener(ev -> basculer(e));
            lignes.put(e, ligne);
            interrupteurs.put(e, i);
            liste.add(ligne);
        }
    }

    // Sélectionne un élément : la ligne est mise en avant et le tronçon est surligné sur la carte.
    // Entrée : e = l'élément choisi
    // Sortie : rien
    private void selectionner(ElementDomaine e) {
        selection = e;
        lignes.forEach((k, v) -> v.setSelectionnee(k == e));
        if (visible()) {
            carte().setSelection(e instanceof Troncon ? Collections.singletonList((Troncon) e) : new ArrayList<>());
        }
    }

    // Ouvre ou ferme un élément (avec confirmation si la fermeture isole des points).
    // Entrée : e = élément
    // Sortie : rien
    void basculer(ElementDomaine e) {
        selectionner(e);
        if (e.estOuvert() && e instanceof Troncon) {
            ResultatAccessibilite r = accessibilite.simulerFermeture(domaine(), Collections.singletonList((Troncon) e));
            if (r.aUnImpact()) {
                carte().marquer(r.getInaccessibles(), r.getPieges());
                carte().setBarres(Collections.singletonList((Troncon) e));
                List<String> noms = new ArrayList<>();
                for (Point p : r.getInaccessibles()) {
                    noms.add("<b>" + p.getNom() + "</b>");
                }
                for (Point p : r.getPieges()) {
                    noms.add("<b>" + p.getNom() + "</b> (sans retour)");
                }
                boolean ok = Confirmation.demander(app, "Fermer " + e.getNom() + " ?",
                        "Cette fermeture isole une partie du domaine : " + String.join(", ", noms)
                                + ".<br><br>Les usagers ne pourront plus s'y rendre depuis les entrées.",
                        "Fermer quand même", true);
                carte().marquer(new ArrayList<>(), new ArrayList<>());
                carte().setBarres(new ArrayList<>());
                if (!ok) {
                    app.notifier("Fermeture annulée : " + e.getNom() + " reste ouverte", Toast.Type.INFO);
                    return;
                }
            }
        }
        if (e.estOuvert()) {
            e.fermer();
        } else {
            e.ouvrir();
        }
        app.etatModifie();
        app.notifier(e.getNom() + " est maintenant " + (e.estOuvert() ? "ouvert(e)" : "fermé(e)")
                + " — visible sur toutes les bornes", e.estOuvert() ? Toast.Type.SUCCES : Toast.Type.ALERTE);
    }

    // Met à jour le petit texte qui dit combien d'éléments sont fermés.
    // Entrée : rien
    // Sortie : rien
    private void majResume() {
        long ferm = lignes.keySet().stream().filter(x -> !x.estOuvert()).count();
        resume.setText(ferm == 0 ? "Tous les éléments sont ouverts." : ferm + " élément(s) fermé(s) actuellement.");
    }

    // Appelée quand l'état du domaine change (ouverture / fermeture).
    // Entrée : rien
    // Sortie : rien
    @Override
    public void etatChange() {
        interrupteurs.forEach((e, i) -> {
            if (i.isActif() != e.estOuvert()) {
                i.setActif(e.estOuvert());
            }
        });
        lignes.values().forEach(LigneElement::majTextes);
        majResume();
    }

    // Appelée à chaque fois que la page devient visible (réafficher ses résultats sur la carte).
    // Entrée : rien
    // Sortie : rien
    @Override
    public void afficher() {
        if (selection instanceof Troncon) {
            carte().setSelection(Collections.singletonList((Troncon) selection));
        }
    }

    // Appelée lors d'un clic sur une piste ou une remontée de la carte.
    // Entrée : t = tronçon cliqué
    // Sortie : rien
    @Override
    public void tronconClique(Troncon t) {
        selectionner(t);
        LigneElement l = lignes.get(t);
        if (l != null) {
            l.scrollRectToVisible(new java.awt.Rectangle(0, 0, l.getWidth(), l.getHeight()));
        }
    }
}
