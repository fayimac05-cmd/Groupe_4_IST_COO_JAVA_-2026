package restaurant.presentation;

import java.awt.*;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.swing.*;
import restaurant.metier.Gerant;
import restaurant.metier.RestaurantService;
import restaurant.metier.Utilisateur;

public class FenetrePrincipale extends JFrame {
    private static final long serialVersionUID = 1L;

    private final CardLayout cartes = new CardLayout();
    private final JPanel contenu = new JPanel(cartes);
    final Map<String, Ecran> ecrans = new LinkedHashMap<>();

    public FenetrePrincipale(RestaurantService service, Utilisateur utilisateur) {
        super("Restaurant - " + utilisateur.getRole() + " (" + utilisateur.getIdentifiant() + ")");
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        ecrans.put("Accueil", new EcranAccueil(service));
        if (utilisateur instanceof Gerant) {
            ecrans.put("Carte", new EcranCarte(service));
            ecrans.put("Recettes", new EcranRecettes(service));
            ecrans.put("Statistiques", new EcranStatistiques(service));
            ecrans.put("Utilisateurs", new EcranUtilisateurs(service, utilisateur.getIdentifiant()));
        } else {
            ecrans.put("Commandes", new EcranCommandes(service));
            ecrans.put("Tables", new EcranTables(service));
        }

        JPanel navigation = new JPanel(new GridLayout(0, 1, 0, 6));
        JMenu menu = new JMenu("Navigation");
        ecrans.forEach((nom, ecran) -> {
            contenu.add(ecran, nom);
            JButton b = new JButton(nom);
            b.addActionListener(e -> afficher(nom));
            navigation.add(b);
            JMenuItem item = new JMenuItem(nom);
            item.addActionListener(e -> afficher(nom));
            menu.add(item);
        });
        JMenu session = new JMenu("Session");
        JMenuItem deconnexion = new JMenuItem("Se déconnecter");
        deconnexion.addActionListener(e -> {
            dispose();
            new FenetreConnexion(service).setVisible(true);
        });
        JMenuItem quitter = new JMenuItem("Quitter");
        quitter.addActionListener(e -> System.exit(0));
        session.add(deconnexion);
        session.add(quitter);
        JMenuBar barre = new JMenuBar();
        barre.add(session);
        barre.add(menu);
        setJMenuBar(barre);

        JPanel gauche = new JPanel(new BorderLayout());
        gauche.setBorder(BorderFactory.createEmptyBorder(12, 8, 8, 8));
        gauche.add(navigation, BorderLayout.NORTH);
        add(gauche, BorderLayout.WEST);
        add(contenu, BorderLayout.CENTER);
        setSize(1050, 650);
        setMinimumSize(new Dimension(850, 500));
        setLocationRelativeTo(null);
        afficher("Accueil");
    }

    void afficher(String nom) {
        Ui.executer(this, () -> {
            ecrans.get(nom).actualiser();
            cartes.show(contenu, nom);
        });
    }
}
