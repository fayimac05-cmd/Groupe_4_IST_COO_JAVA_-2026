package restaurant.presentation;

import java.awt.BorderLayout;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import restaurant.metier.*;

class EcranTables extends Ecran {
    private static final long serialVersionUID = 1L;
    private final RestaurantService service;
    private final DefaultTableModel modele = Ui.modele("Numéro", "Couverts", "État", "Commande");
    private final JTable table = Ui.table(modele);

    EcranTables(RestaurantService service) {
        this.service = service;
        add(Ui.entete("Tables", new JLabel("Rechercher"), Ui.recherche(table),
                Ui.bouton("Ajouter", this, this::ajouter),
                Ui.bouton("Modifier", this, this::modifier),
                Ui.bouton("Supprimer", this, this::supprimer)), BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
    }

    private void ajouter() {
        JTextField numero = new JTextField();
        JTextField couverts = new JTextField();
        Ui.formulaire(this, "Nouvelle table",
                () -> service.ajouterTable((int) Ui.entier(numero, "Numéro"), (int) Ui.entier(couverts, "Couverts")),
                "Numéro *", numero, "Couverts *", couverts);
        actualiser();
    }

    private void modifier() {
        TableRestaurant t = service.getTable(Ui.selection(table));
        JTextField couverts = new JTextField(String.valueOf(t.getCouverts()));
        JComboBox<EtatTable> etat = new JComboBox<>(EtatTable.values());
        etat.setSelectedItem(t.getEtat());
        Ui.formulaire(this, "Modifier la table " + t.getNumero(),
                () -> service.modifierTable(t.getNumero(), (int) Ui.entier(couverts, "Couverts"),
                        (EtatTable) etat.getSelectedItem()),
                "Couverts *", couverts, "État *", etat);
        actualiser();
    }

    private void supprimer() {
        int numero = Ui.selection(table);
        if (Ui.confirmer(this, "Supprimer la table " + numero + " ?")) {
            service.supprimerTable(numero);
            actualiser();
        }
    }

    @Override
    void actualiser() {
        modele.setRowCount(0);
        for (TableRestaurant t : service.getTables()) {
            Commande c = service.commandeActive(t.getNumero());
            modele.addRow(new Object[] {t.getNumero(), t.getCouverts(), t.getEtat(),
                    c == null ? "" : "N° " + c.getId() + " (" + c.getStatut() + ")"});
        }
    }
}
