package restaurant.metier;

import java.io.Serializable;

/** Plat, boisson ou dessert de la carte. */
public class ElementCarte implements Serializable {
    private static final long serialVersionUID = 1L;

    private final int id;
    private String nom;
    private long prix; // en FCFA
    private Categorie categorie;
    private boolean disponible;

    ElementCarte(int id, String nom, long prix, Categorie categorie, boolean disponible) {
        this.id = id;
        modifier(nom, prix, categorie, disponible);
    }

    void modifier(String nom, long prix, Categorie categorie, boolean disponible) {
        this.nom = nom;
        this.prix = prix;
        this.categorie = categorie;
        this.disponible = disponible;
    }

    public int getId() { return id; }
    public String getNom() { return nom; }
    public long getPrix() { return prix; }
    public Categorie getCategorie() { return categorie; }
    public boolean isDisponible() { return disponible; }

    /** Reconstruction depuis la base de données (couche persistance). */
    public static ElementCarte restaurer(int id, String nom, long prix, Categorie categorie, boolean disponible) {
        return new ElementCarte(id, nom, prix, categorie, disponible);
    }
}
