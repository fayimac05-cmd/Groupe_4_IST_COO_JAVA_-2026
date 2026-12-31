package restaurant.presentation;

import java.awt.*;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.swing.*;
import restaurant.metier.RestaurantService;

class EcranStatistiques extends Ecran {
    private static final long serialVersionUID = 1L;
    private final RestaurantService service;
    private final JTextField debut = new JTextField(9);
    private final JTextField fin = new JTextField(9);
    private final Histogramme elements = new Histogramme();
    private final Histogramme chiffre = new Histogramme();

    EcranStatistiques(RestaurantService service) {
        this.service = service;
        debut.setText(service.aujourdhui().minusDays(29).format(Ui.DATE));
        fin.setText(service.aujourdhui().format(Ui.DATE));
        add(Ui.entete("Statistiques", new JLabel("Du"), debut, new JLabel("au"), fin,
                Ui.bouton("Afficher", this, this::actualiser)), BorderLayout.NORTH);
        JPanel centre = new JPanel(new GridLayout(2, 1, 8, 8));
        centre.add(cadre("Éléments les plus commandés (quantités vendues)", elements));
        centre.add(cadre("Chiffre d'affaires par jour", chiffre));
        add(centre, BorderLayout.CENTER);
    }

    private static JScrollPane cadre(String titre, Histogramme h) {
        JScrollPane s = new JScrollPane(h);
        s.setBorder(BorderFactory.createTitledBorder(titre));
        return s;
    }

    @Override
    void actualiser() {
        LocalDate d = Ui.date(debut, "Date de début");
        LocalDate f = Ui.date(fin, "Date de fin");
        Map<String, Long> ventes = new LinkedHashMap<>();
        service.elementsLesPlusCommandes(d, f).forEach((nom, q) -> ventes.put(nom, q.longValue()));
        elements.afficher(ventes, String::valueOf);
        Map<String, Long> jours = new LinkedHashMap<>();
        service.chiffreAffairesParJour(d, f).forEach((jour, v) -> jours.put(jour.format(Ui.DATE), v));
        chiffre.afficher(jours, Ui::montant);
    }
}
