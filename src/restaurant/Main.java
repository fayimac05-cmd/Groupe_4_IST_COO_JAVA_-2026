package restaurant;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import restaurant.donnees.Depot;
import restaurant.donnees.DepotFichier;
import restaurant.donnees.DepotMySQL;
import restaurant.metier.Donnees;
import restaurant.donnees.PersistanceException;
import restaurant.metier.RestaurantService;
import restaurant.presentation.FenetreConnexion;
import restaurant.presentation.Ui;

/** Point d'entrée de l'application. */
public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception e) {
                // L'apparence par défaut de Swing reste utilisée.
            }
            Thread.currentThread().setUncaughtExceptionHandler((t, e) -> Ui.erreurInattendue(null, e));
            try {
                RestaurantService service = new RestaurantService(choisirDepot());
                new FenetreConnexion(service).setVisible(true);
            } catch (PersistanceException e) {
                JOptionPane.showMessageDialog(null, e.getMessage(), "Démarrage impossible",
                        JOptionPane.ERROR_MESSAGE);
            }
        });
    }

    /** MySQL si le fichier base.properties existe, sinon le fichier local. */
    private static Depot choisirDepot() {
        DepotFichier fichier = new DepotFichier(Path.of("donnees", "restaurant.dat"));
        Path configuration = Path.of("base.properties");
        if (!Files.exists(configuration)) return fichier;

        Properties p = new Properties();
        try (Reader lecture = Files.newBufferedReader(configuration)) {
            p.load(lecture);
        } catch (IOException e) {
            throw new PersistanceException("Impossible de lire base.properties.", e);
        }
        Depot mysql = new DepotMySQL(p.getProperty("url", ""), p.getProperty("utilisateur", ""),
                p.getProperty("motdepasse", ""));
        // Première utilisation de la base : on y recopie les données déjà saisies.
        if (mysql.charger() == null) {
            Donnees existantes = fichier.charger();
            if (existantes != null) mysql.sauvegarder(existantes);
        }
        return mysql;
    }
}
