package restaurant.presentation;

import java.awt.BorderLayout;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import restaurant.metier.*;

class EcranCarte extends Ecran {
    private static final long serialVersionUID = 1L;
    private final RestaurantService service;
    private final DefaultTableModel modele = Ui.modele("N°", "Nom", "Catégorie", "Prix", "Disponible");
    private final JTable table = Ui.table(modele);

    EcranCarte(RestaurantService service) {
        this.service = service;
        add(Ui.entete("Carte", new JLabel("Rechercher"), Ui.recherche(table),
                Ui.bouton("Ajouter", this, () -> saisir(null)),
                Ui.bouton("Modifier", this, () -> saisir(service.getElement(Ui.selection(table)))),
                Ui.bouton("Supprimer", this, this::supprimer)), BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
    }

    private void saisir(ElementCarte e) {
        JTextField nom = new JTextField(e == null ? "" : e.getNom());
        JTextField prix = new JTextField(e == null ? "" : String.valueOf(e.getPrix()));
        JComboBox<Categorie> categorie = new JComboBox<>(Categorie.values());
        if (e != null) categorie.setSelectedItem(e.getCategorie());
        JCheckBox disponible = new JCheckBox("Disponible", e == null || e.isDisponible());
        Ui.formulaire(this, e == null ? "Nouvel élément" : "Modifier l'élément",
                () -> service.enregistrerElement(e == null ? null : e.getId(), nom.getText(),
                        Ui.entier(prix, "Prix"), (Categorie) categorie.getSelectedItem(), disponible.isSelected()),
                "Nom *", nom, "Prix (FCFA) *", prix, "Catégorie *", categorie, "", disponible);
        actualiser();
    }

    private void supprimer() {
        ElementCarte e = service.getElement(Ui.selection(table));
        if (Ui.confirmer(this, "Supprimer « " + e.getNom() + " » de la carte ?")) {
            service.supprimerElement(e.getId());
            actualiser();
        }
    }

    @Override
    void actualiser() {
        modele.setRowCount(0);
        for (ElementCarte e : service.getCarte()) {
            modele.addRow(new Object[] {e.getId(), e.getNom(), e.getCategorie(), Ui.montant(e.getPrix()),
                    e.isDisponible() ? "Oui" : "Non"});
        }
    }
}
