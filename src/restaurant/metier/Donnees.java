package restaurant.metier;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Ensemble des objets persistés. */
public class Donnees implements Serializable {
    private static final long serialVersionUID = 1L;

    final List<ElementCarte> carte = new ArrayList<>();
    final List<TableRestaurant> tables = new ArrayList<>();
    final List<Commande> commandes = new ArrayList<>();
    final List<Utilisateur> utilisateurs = new ArrayList<>();
    int prochainElement = 1;
    int prochaineCommande = 1;

    /** Reconstruction depuis la base de données (couche persistance). */
    public static Donnees restaurer(List<ElementCarte> carte, List<TableRestaurant> tables,
            List<Commande> commandes, List<Utilisateur> utilisateurs, int prochainElement, int prochaineCommande) {
        Donnees d = new Donnees();
        d.carte.addAll(carte);
        d.tables.addAll(tables);
        d.commandes.addAll(commandes);
        d.utilisateurs.addAll(utilisateurs);
        d.prochainElement = prochainElement;
        d.prochaineCommande = prochaineCommande;
        return d;
    }

    public List<ElementCarte> getCarte() { return Collections.unmodifiableList(carte); }
    public List<TableRestaurant> getTables() { return Collections.unmodifiableList(tables); }
    public List<Commande> getCommandes() { return Collections.unmodifiableList(commandes); }
    public List<Utilisateur> getUtilisateurs() { return Collections.unmodifiableList(utilisateurs); }
    public int getProchainElement() { return prochainElement; }
    public int getProchaineCommande() { return prochaineCommande; }
}
