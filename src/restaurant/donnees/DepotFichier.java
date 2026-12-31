package restaurant.donnees;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import restaurant.metier.Donnees;

/** Persistance par sérialisation Java dans un fichier. */
public class DepotFichier implements Depot {
    private final Path fichier;

    public DepotFichier(Path fichier) {
        this.fichier = fichier.toAbsolutePath();
    }

    @Override
    public Donnees charger() {
        if (!Files.exists(fichier)) {
            return null;
        }
        try (ObjectInputStream in = new ObjectInputStream(Files.newInputStream(fichier))) {
            return (Donnees) in.readObject();
        } catch (IOException | ClassNotFoundException | ClassCastException e) {
            throw new PersistanceException("Impossible de lire le fichier de données :\n" + fichier
                    + "\nIl est peut-être endommagé. Il n'a pas été modifié.", e);
        }
    }

    @Override
    public void sauvegarder(Donnees donnees) {
        // Écriture dans un fichier temporaire puis remplacement : une panne ne détruit pas l'ancien.
        Path temporaire = fichier.resolveSibling(fichier.getFileName() + ".tmp");
        try {
            Files.createDirectories(fichier.getParent());
            try (ObjectOutputStream out = new ObjectOutputStream(Files.newOutputStream(temporaire))) {
                out.writeObject(donnees);
            }
            try {
                Files.move(temporaire, fichier, StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temporaire, fichier, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            throw new PersistanceException("Impossible d'enregistrer les données dans :\n" + fichier
                    + "\nVérifiez l'espace disque et les droits d'écriture.", e);
        }
    }
}
