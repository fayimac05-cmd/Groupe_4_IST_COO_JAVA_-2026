package restaurant.presentation;

import java.awt.*;
import java.util.Arrays;
import javax.swing.*;
import restaurant.metier.RestaurantService;
import restaurant.metier.Utilisateur;

public class FenetreConnexion extends JFrame {
    private static final long serialVersionUID = 1L;

    public FenetreConnexion(RestaurantService service) {
        super("Restaurant - Connexion");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        JTextField identifiant = new JTextField(18);
        JPasswordField motDePasse = new JPasswordField(18);
        JButton connexion = new JButton("Se connecter");
        connexion.addActionListener(e -> Ui.executer(this, () -> {
            char[] saisi = motDePasse.getPassword();
            try {
                Utilisateur u = service.authentifier(identifiant.getText(), saisi);
                dispose();
                new FenetrePrincipale(service, u).setVisible(true);
            } finally {
                Arrays.fill(saisi, '\0');
                motDePasse.setText("");
            }
        }));

        JPanel p = new JPanel(new GridBagLayout());
        p.setBorder(BorderFactory.createEmptyBorder(24, 32, 24, 32));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(6, 6, 6, 6);
        c.fill = GridBagConstraints.HORIZONTAL;
        c.gridx = 0;
        c.gridwidth = 2;
        JLabel titre = new JLabel("Gestion du restaurant", SwingConstants.CENTER);
        titre.setFont(titre.getFont().deriveFont(Font.BOLD, 20f));
        p.add(titre, c);
        c.gridwidth = 1;
        c.gridy = 1;
        p.add(new JLabel("Identifiant"), c);
        c.gridx = 1;
        p.add(identifiant, c);
        c.gridx = 0;
        c.gridy = 2;
        p.add(new JLabel("Mot de passe"), c);
        c.gridx = 1;
        p.add(motDePasse, c);
        c.gridy = 3;
        p.add(connexion, c);
        setContentPane(p);
        getRootPane().setDefaultButton(connexion);
        pack();
        setResizable(false);
        setLocationRelativeTo(null);
    }
}
