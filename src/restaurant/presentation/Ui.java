package restaurant.presentation;

import java.awt.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.regex.Pattern;
import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import restaurant.donnees.PersistanceException;
import restaurant.metier.MetierException;

/** Outils communs aux écrans : messages, validation des saisies, listes avec recherche. */
public final class Ui {
    static final DateTimeFormatter DATE =
            DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);
    static final DateTimeFormatter DATE_HEURE = DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm");

    private Ui() { }

    static String montant(long valeur) {
        return String.format(java.util.Locale.FRANCE, "%,d", valeur)
                .replace('\u202f', ' ').replace('\u00a0', ' ') + " FCFA";
    }

    /** Exécute une action et traduit les exceptions en messages compréhensibles. */
    static boolean executer(Component parent, Runnable action) {
        try {
            action.run();
            return true;
        } catch (MetierException e) {
            JOptionPane.showMessageDialog(parent, e.getMessage(), "Action impossible", JOptionPane.WARNING_MESSAGE);
        } catch (PersistanceException e) {
            JOptionPane.showMessageDialog(parent, e.getMessage(), "Erreur d'enregistrement", JOptionPane.ERROR_MESSAGE);
        } catch (RuntimeException e) {
            erreurInattendue(parent, e);
        }
        return false;
    }

    public static void erreurInattendue(Component parent, Throwable e) {
        e.printStackTrace();
        JOptionPane.showMessageDialog(parent, "Une erreur inattendue s'est produite. L'action n'a pas abouti.",
                "Erreur", JOptionPane.ERROR_MESSAGE);
    }

    static boolean confirmer(Component parent, String question) {
        return JOptionPane.showConfirmDialog(parent, question, "Confirmation",
                JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION;
    }

    static long entier(JTextField champ, String nom) {
        String texte = champ.getText().replaceAll("[\\s\u00a0\u202f]", "");
        if (texte.isEmpty()) throw new MetierException("Le champ « " + nom + " » est obligatoire.");
        if (!texte.matches("\\d{1,9}")) {
            throw new MetierException("Le champ « " + nom + " » doit être un nombre entier positif.");
        }
        return Long.parseLong(texte);
    }

    static LocalDate date(JTextField champ, String nom) {
        String texte = champ.getText().trim();
        if (texte.isEmpty()) throw new MetierException("Le champ « " + nom + " » est obligatoire.");
        try {
            return LocalDate.parse(texte, DATE);
        } catch (DateTimeParseException e) {
            throw new MetierException(nom + " : date invalide. Format attendu jj/mm/aaaa, par exemple 05/03/2026.");
        }
    }

    static DefaultTableModel modele(String... colonnes) {
        return new DefaultTableModel(colonnes, 0) {
            @Override
            public boolean isCellEditable(int ligne, int colonne) { return false; }

            @Override
            public Class<?> getColumnClass(int colonne) {
                for (int i = 0; i < getRowCount(); i++) {
                    Object v = getValueAt(i, colonne);
                    if (v != null) return v instanceof Integer ? Integer.class : Object.class;
                }
                return Object.class;
            }
        };
    }

    static JTable table(DefaultTableModel modele) {
        JTable t = new JTable(modele);
        t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        t.setRowHeight(26);
        t.setFillsViewportHeight(true);
        t.getTableHeader().setReorderingAllowed(false);
        t.setAutoCreateRowSorter(true);
        return t;
    }

    /** Champ de recherche qui filtre toutes les colonnes, sans tenir compte de la casse. */
    static JTextField recherche(JTable table) {
        JTextField champ = new JTextField(20);
        Runnable filtrer = () -> {
            @SuppressWarnings("unchecked")
            TableRowSorter<DefaultTableModel> tri = (TableRowSorter<DefaultTableModel>) table.getRowSorter();
            tri.setRowFilter(RowFilter.regexFilter("(?iu)" + Pattern.quote(champ.getText().trim())));
        };
        champ.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { filtrer.run(); }
            public void removeUpdate(DocumentEvent e) { filtrer.run(); }
            public void changedUpdate(DocumentEvent e) { filtrer.run(); }
        });
        return champ;
    }

    /** Valeur de la première colonne de la ligne sélectionnée. */
    static int selection(JTable table) {
        int ligne = table.getSelectedRow();
        if (ligne < 0) throw new MetierException("Sélectionnez d'abord une ligne dans la liste.");
        return (Integer) table.getModel().getValueAt(table.convertRowIndexToModel(ligne), 0);
    }

    static JButton bouton(String texte, Component parent, Runnable action) {
        JButton b = new JButton(texte);
        b.addActionListener(e -> executer(parent, action));
        return b;
    }

    static JPanel barre(Component... composants) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        for (Component c : composants) p.add(c);
        return p;
    }

    static JPanel entete(String titre, Component... outils) {
        JLabel l = new JLabel(titre);
        l.setFont(l.getFont().deriveFont(Font.BOLD, 20f));
        l.setBorder(BorderFactory.createEmptyBorder(0, 6, 4, 0));
        JPanel p = new JPanel(new BorderLayout());
        p.add(l, BorderLayout.NORTH);
        p.add(barre(outils), BorderLayout.SOUTH);
        return p;
    }

    /** Formulaire modal ; reste ouvert tant que la saisie est refusée. */
    static void formulaire(Component parent, String titre, Runnable valider, Object... libellesEtChamps) {
        JPanel p = new JPanel(new GridLayout(0, 2, 8, 8));
        for (int i = 0; i < libellesEtChamps.length; i += 2) {
            p.add(new JLabel((String) libellesEtChamps[i]));
            p.add((Component) libellesEtChamps[i + 1]);
        }
        while (JOptionPane.showConfirmDialog(parent, p, titre, JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
            if (executer(parent, valider)) return;
        }
    }
}
