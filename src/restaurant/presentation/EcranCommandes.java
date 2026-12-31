package restaurant.presentation;

import java.awt.BorderLayout;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import restaurant.metier.*;

class EcranCommandes extends Ecran {
    private static final long serialVersionUID = 1L;
    private final RestaurantService service;
    private final DefaultTableModel modele = Ui.modele("N°", "Date", "Type", "Table", "Statut", "Total");
    private final JTable table = Ui.table(modele);

    EcranCommandes(RestaurantService service) {
        this.service = service;
        JPanel haut = new JPanel(new BorderLayout());
        haut.add(Ui.entete("Commandes", new JLabel("Rechercher"), Ui.recherche(table),
                Ui.bouton("Nouvelle commande", this, () -> saisir(null)),
                Ui.bouton("Modifier", this, () -> saisir(service.getCommande(Ui.selection(table))))),
                BorderLayout.NORTH);
        haut.add(Ui.barre(
                Ui.bouton("Marquer servie", this, this::servir),
                Ui.bouton("Marquer payée", this, this::payer),
                Ui.bouton("Addition", this,
                        () -> DialogueAddition.afficher(this, service.getCommande(Ui.selection(table)))),
                Ui.bouton("Annuler la commande", this, this::annuler)), BorderLayout.SOUTH);
        add(haut, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
    }

    private void saisir(Commande c) {
        if (c != null && c.getStatut() != StatutCommande.EN_COURS) {
            throw new MetierException("Seule une commande en cours peut être modifiée.");
        }
        new DialogueCommande(SwingUtilities.getWindowAncestor(this), service, c).setVisible(true);
        actualiser();
    }

    private void servir() {
        service.marquerServie(Ui.selection(table));
        actualiser();
    }

    private void payer() {
        Commande c = service.getCommande(Ui.selection(table));
        if (c.getStatut() != StatutCommande.SERVIE) {
            throw new MetierException("Seule une commande servie peut être marquée comme payée.");
        }
        if (Ui.confirmer(this, "Encaisser " + Ui.montant(c.getTotal()) + " pour la commande n° " + c.getId() + " ?")) {
            service.marquerPayee(c.getId());
            actualiser();
        }
    }

    private void annuler() {
        int id = Ui.selection(table);
        if (Ui.confirmer(this, "Annuler la commande n° " + id + " ?")) {
            service.annulerCommande(id);
            actualiser();
        }
    }

    @Override
    void actualiser() {
        modele.setRowCount(0);
        for (Commande c : service.getCommandes()) {
            modele.addRow(new Object[] {c.getId(), c.getDateCreation().format(Ui.DATE_HEURE), c.getType(),
                    c.getNumeroTable() == null ? "-" : "Table " + c.getNumeroTable(), c.getStatut(),
                    Ui.montant(c.getTotal())});
        }
    }
}
