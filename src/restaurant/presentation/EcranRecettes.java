package restaurant.presentation;

import java.awt.*;
import java.time.LocalDate;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import restaurant.metier.*;

class EcranRecettes extends Ecran {
    private static final long serialVersionUID = 1L;
    private final RestaurantService service;
    private final DefaultTableModel modele = Ui.modele("N°", "Payée le", "Type", "Total");
    private final JTable table = Ui.table(modele);
    private final JTextField debut = new JTextField(9);
    private final JTextField fin = new JTextField(9);
    private final JLabel total = new JLabel();

    EcranRecettes(RestaurantService service) {
        this.service = service;
        String jour = service.aujourdhui().format(Ui.DATE);
        debut.setText(jour);
        fin.setText(jour);
        add(Ui.entete("Recettes", new JLabel("Du"), debut, new JLabel("au"), fin,
                Ui.bouton("Afficher", this, this::actualiser),
                new JLabel("Rechercher"), Ui.recherche(table),
                Ui.bouton("Addition", this,
                        () -> DialogueAddition.afficher(this, service.getCommande(Ui.selection(table))))),
                BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        total.setFont(total.getFont().deriveFont(Font.BOLD, 18f));
        add(total, BorderLayout.SOUTH);
    }

    @Override
    void actualiser() {
        modele.setRowCount(0);
        total.setText("");
        LocalDate d = Ui.date(debut, "Date de début");
        LocalDate f = Ui.date(fin, "Date de fin");
        for (Commande c : service.commandesPayees(d, f)) {
            modele.addRow(new Object[] {c.getId(), c.getDatePaiement().format(Ui.DATE_HEURE), c.getType(),
                    Ui.montant(c.getTotal())});
        }
        total.setText("Recette de la période : " + Ui.montant(service.recette(d, f))
                + "  (" + modele.getRowCount() + " commande(s))");
    }
}
