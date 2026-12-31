package restaurant.presentation;

import java.awt.*;
import java.time.LocalDate;
import javax.swing.*;
import restaurant.metier.*;

class EcranAccueil extends Ecran {
    private static final long serialVersionUID = 1L;
    private final RestaurantService service;
    private final JPanel tuiles = new JPanel(new GridLayout(2, 2, 12, 12));

    EcranAccueil(RestaurantService service) {
        this.service = service;
        add(Ui.entete("Accueil"), BorderLayout.NORTH);
        JPanel haut = new JPanel(new BorderLayout());
        haut.add(tuiles, BorderLayout.NORTH);
        add(haut, BorderLayout.CENTER);
    }

    @Override
    void actualiser() {
        LocalDate jour = service.aujourdhui();
        long libres = service.getTables().stream().filter(t -> t.getEtat() == EtatTable.LIBRE).count();
        long enCours = service.getCommandes().stream().filter(c -> c.getStatut() == StatutCommande.EN_COURS).count();
        long aPayer = service.getCommandes().stream().filter(c -> c.getStatut() == StatutCommande.SERVIE).count();
        tuiles.removeAll();
        tuile("Tables libres", libres + " / " + service.getTables().size());
        tuile("Commandes en cours", String.valueOf(enCours));
        tuile("Servies à encaisser", String.valueOf(aPayer));
        tuile("Recette du jour", Ui.montant(service.recette(jour, jour)));
        tuiles.revalidate();
        tuiles.repaint();
    }

    private void tuile(String titre, String valeur) {
        JLabel v = new JLabel(valeur, SwingConstants.CENTER);
        v.setFont(v.getFont().deriveFont(Font.BOLD, 30f));
        v.setBorder(BorderFactory.createEmptyBorder(22, 8, 22, 8));
        JPanel p = new JPanel(new BorderLayout());
        p.setBorder(BorderFactory.createTitledBorder(titre));
        p.add(v);
        tuiles.add(p);
    }
}
