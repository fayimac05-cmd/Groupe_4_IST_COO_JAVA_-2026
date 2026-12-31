package restaurant.presentation;

import java.awt.*;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import restaurant.metier.*;

/** Saisie ou modification d'une commande. */
class DialogueCommande extends JDialog {
    private static final long serialVersionUID = 1L;

    private final RestaurantService service;
    private final JComboBox<TypeCommande> type = new JComboBox<>(TypeCommande.values());
    private final JComboBox<TableRestaurant> tables = new JComboBox<>();
    private final DefaultTableModel modeleCarte = Ui.modele("N°", "Nom", "Catégorie", "Prix");
    private final DefaultTableModel modeleLignes = Ui.modele("N°", "Nom", "Quantité", "Montant");
    private final JTable carte = Ui.table(modeleCarte);
    private final JTable lignes = Ui.table(modeleLignes);
    private final JTextField quantite = new JTextField("1", 4);
    private final JLabel total = new JLabel();
    private final Map<Integer, Integer> quantites = new LinkedHashMap<>();
    private final Commande commande; // null pour une nouvelle commande

    DialogueCommande(Window parent, RestaurantService service, Commande commande) {
        super(parent, commande == null ? "Nouvelle commande" : "Commande n° " + commande.getId(),
                ModalityType.APPLICATION_MODAL);
        this.service = service;
        this.commande = commande;

        // Tables sans commande, plus celle de la commande modifiée.
        for (TableRestaurant t : service.getTables()) {
            Commande active = service.commandeActive(t.getNumero());
            if (active == null || active == commande) tables.addItem(t);
        }
        // Seuls les éléments disponibles sont proposés.
        service.getCarte().stream().filter(ElementCarte::isDisponible).forEach(e -> modeleCarte.addRow(
                new Object[] {e.getId(), e.getNom(), e.getCategorie(), Ui.montant(e.getPrix())}));

        if (commande != null) {
            type.setSelectedItem(commande.getType());
            if (commande.getNumeroTable() != null) tables.setSelectedItem(service.getTable(commande.getNumeroTable()));
            commande.getLignes().forEach(l -> quantites.put(l.getElementId(), l.getQuantite()));
        }
        type.addActionListener(e -> {
            tables.setEnabled(type.getSelectedItem() == TypeCommande.SUR_PLACE);
            rafraichirLignes();
        });
        tables.setEnabled(type.getSelectedItem() == TypeCommande.SUR_PLACE);

        for (JTable t : new JTable[] {carte, lignes}) {
            t.getColumnModel().getColumn(0).setMaxWidth(45);
            t.getColumnModel().getColumn(1).setPreferredWidth(220);
        }

        JPanel gauche = new JPanel(new BorderLayout(4, 4));
        gauche.setBorder(BorderFactory.createTitledBorder("Carte disponible"));
        gauche.add(Ui.barre(new JLabel("Rechercher"), Ui.recherche(carte)), BorderLayout.NORTH);
        gauche.add(new JScrollPane(carte));
        gauche.add(Ui.barre(new JLabel("Quantité"), quantite, Ui.bouton("Ajouter", this, this::ajouter)),
                BorderLayout.SOUTH);

        JPanel droite = new JPanel(new BorderLayout(4, 4));
        droite.setBorder(BorderFactory.createTitledBorder("Lignes de la commande"));
        droite.add(new JScrollPane(lignes));
        droite.add(Ui.barre(Ui.bouton("Retirer la ligne", this, () -> {
            quantites.remove(Ui.selection(lignes));
            rafraichirLignes();
        }), total), BorderLayout.SOUTH);

        JPanel centre = new JPanel(new GridLayout(1, 2, 8, 8));
        centre.add(gauche);
        centre.add(droite);
        JButton annuler = new JButton("Fermer");
        annuler.addActionListener(e -> dispose());
        JPanel bas = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        bas.add(annuler);
        bas.add(Ui.bouton("Enregistrer la commande", this, this::enregistrer));

        add(Ui.barre(new JLabel("Type"), type, new JLabel("Table"), tables), BorderLayout.NORTH);
        add(centre);
        add(bas, BorderLayout.SOUTH);
        rafraichirLignes();
        setSize(960, 520);
        setLocationRelativeTo(parent);
    }

    private void ajouter() {
        int id = Ui.selection(carte);
        long q = Ui.entier(quantite, "Quantité");
        long cumul = q + quantites.getOrDefault(id, 0);
        if (q < 1 || cumul > 999) throw new MetierException("La quantité doit être comprise entre 1 et 999.");
        quantites.put(id, (int) cumul);
        rafraichirLignes();
    }

    private void rafraichirLignes() {
        modeleLignes.setRowCount(0);
        long somme = 0;
        for (Map.Entry<Integer, Integer> entree : quantites.entrySet()) {
            LigneCommande ancienne = commande == null ? null : commande.getLignes().stream()
                    .filter(l -> l.getElementId() == entree.getKey()).findFirst().orElse(null);
            String nom;
            long prix;
            if (ancienne != null) {
                nom = ancienne.getNom();
                prix = ancienne.getPrixUnitaire();
            } else {
                ElementCarte e = service.getElement(entree.getKey());
                nom = e.getNom();
                prix = e.getPrix();
            }
            long montant = prix * entree.getValue();
            somme += montant;
            modeleLignes.addRow(new Object[] {entree.getKey(), nom, entree.getValue(), Ui.montant(montant)});
        }
        String remise = type.getSelectedItem() == TypeCommande.A_EMPORTER ? " (avant remise de 5 %)" : "";
        total.setText("Total : " + Ui.montant(somme) + remise);
    }

    private void enregistrer() {
        TypeCommande t = (TypeCommande) type.getSelectedItem();
        TableRestaurant choisie = (TableRestaurant) tables.getSelectedItem();
        Integer numero = t == TypeCommande.SUR_PLACE && choisie != null ? choisie.getNumero() : null;
        if (commande == null) {
            service.creerCommande(t, numero, quantites);
        } else {
            service.modifierCommande(commande.getId(), t, numero, quantites);
        }
        dispose();
    }
}
