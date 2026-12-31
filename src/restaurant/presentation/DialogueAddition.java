package restaurant.presentation;

import java.awt.*;
import java.awt.print.PrinterException;
import javax.swing.*;
import restaurant.metier.*;

final class DialogueAddition {
    private DialogueAddition() { }

    static String texte(Commande c) {
        String trait = "-".repeat(56) + "\n";
        StringBuilder s = new StringBuilder("ADDITION - Commande n° " + c.getId() + "\n")
                .append(c.getDateCreation().format(Ui.DATE_HEURE)).append("  ").append(c.getType());
        if (c.getNumeroTable() != null) s.append("  Table ").append(c.getNumeroTable());
        s.append('\n').append(trait)
                .append(String.format("%-28s %3s %9s %13s%n", "Désignation", "Qté", "P.U.", "Montant"))
                .append(trait);
        for (LigneCommande l : c.getLignes()) {
            String nom = l.getNom().length() > 28 ? l.getNom().substring(0, 28) : l.getNom();
            s.append(String.format("%-28s %3d %9d %13d%n", nom, l.getQuantite(), l.getPrixUnitaire(), l.getMontant()));
        }
        s.append(trait);
        if (c.getRemise() > 0) {
            s.append(String.format("%-42s %13s%n", "Sous-total", Ui.montant(c.getSousTotal())));
            s.append(String.format("%-42s %13s%n", "Remise à emporter (5 %)", "-" + Ui.montant(c.getRemise())));
        }
        s.append(String.format("%-42s %13s%n", "TOTAL À PAYER", Ui.montant(c.getTotal())));
        return s.toString();
    }

    static void afficher(Component parent, Commande c) {
        if (c.getStatut() == StatutCommande.ANNULEE) {
            throw new MetierException("Cette commande est annulée : il n'y a pas d'addition.");
        }
        JTextArea zone = new JTextArea(texte(c), 18, 58);
        zone.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        zone.setEditable(false);
        Object[] choix = {"Imprimer", "Fermer"};
        int reponse = JOptionPane.showOptionDialog(parent, new JScrollPane(zone), "Addition",
                JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE, null, choix, choix[1]);
        if (reponse == 0) {
            try {
                zone.print();
            } catch (PrinterException e) {
                throw new MetierException("L'impression a échoué. Vérifiez qu'une imprimante est disponible.");
            }
        }
    }
}
