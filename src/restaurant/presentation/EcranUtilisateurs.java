package restaurant.presentation;

import java.awt.BorderLayout;
import java.util.Arrays;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import restaurant.metier.*;

/** Gestion des comptes, réservée au gérant. */
class EcranUtilisateurs extends Ecran {
    private static final long serialVersionUID = 1L;
    private final transient RestaurantService service;
    private final String connecte;
    private final DefaultTableModel modele = Ui.modele("Identifiant", "Rôle");
    private final JTable table = Ui.table(modele);

    EcranUtilisateurs(RestaurantService service, String connecte) {
        this.service = service;
        this.connecte = connecte;
        add(Ui.entete("Utilisateurs", new JLabel("Rechercher"), Ui.recherche(table),
                Ui.bouton("Ajouter", this, this::ajouter),
                Ui.bouton("Changer le mot de passe", this, this::changer),
                Ui.bouton("Supprimer", this, this::supprimer)), BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
    }

    private String selection() {
        int ligne = table.getSelectedRow();
        if (ligne < 0) throw new MetierException("Sélectionnez d'abord un compte dans la liste.");
        return (String) table.getValueAt(ligne, 0);
    }

    private void ajouter() {
        JTextField identifiant = new JTextField();
        JPasswordField mdp = new JPasswordField();
        JPasswordField confirmation = new JPasswordField();
        JComboBox<Role> role = new JComboBox<>(Role.values());
        Ui.formulaire(this, "Nouvel utilisateur",
                () -> service.ajouterUtilisateur(identifiant.getText(), confirme(mdp, confirmation),
                        (Role) role.getSelectedItem()),
                "Identifiant *", identifiant, "Mot de passe *", mdp, "Confirmation *", confirmation,
                "Rôle *", role);
        actualiser();
    }

    private void changer() {
        String identifiant = selection();
        JPasswordField mdp = new JPasswordField();
        JPasswordField confirmation = new JPasswordField();
        Ui.formulaire(this, "Mot de passe de " + identifiant,
                () -> service.changerMotDePasse(identifiant, confirme(mdp, confirmation)),
                "Nouveau mot de passe *", mdp, "Confirmation *", confirmation);
    }

    private static char[] confirme(JPasswordField mdp, JPasswordField confirmation) {
        char[] saisi = mdp.getPassword();
        if (!Arrays.equals(saisi, confirmation.getPassword())) {
            throw new MetierException("Les deux mots de passe sont différents.");
        }
        return saisi;
    }

    private void supprimer() {
        String identifiant = selection();
        if (Ui.confirmer(this, "Supprimer le compte « " + identifiant + " » ?")) {
            service.supprimerUtilisateur(identifiant, connecte);
            actualiser();
        }
    }

    @Override
    void actualiser() {
        modele.setRowCount(0);
        for (Utilisateur u : service.getUtilisateurs()) {
            modele.addRow(new Object[] {u.getIdentifiant(), u.getRole()});
        }
    }
}
