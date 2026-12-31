package restaurant.metier;

import java.io.Serializable;

/** Le nom et le prix sont copiés : changer la carte ne modifie pas les anciennes additions. */
public class LigneCommande implements Serializable {
    private static final long serialVersionUID = 1L;

    private final int elementId;
    private final String nom;
    private final long prixUnitaire;
    private final int quantite;

    LigneCommande(int elementId, String nom, long prixUnitaire, int quantite) {
        this.elementId = elementId;
        this.nom = nom;
        this.prixUnitaire = prixUnitaire;
        this.quantite = quantite;
    }

    public int getElementId() { return elementId; }
    public String getNom() { return nom; }
    public long getPrixUnitaire() { return prixUnitaire; }
    public int getQuantite() { return quantite; }
    public long getMontant() { return prixUnitaire * quantite; }

    /** Reconstruction depuis la base de données (couche persistance). */
    public static LigneCommande restaurer(int elementId, String nom, long prixUnitaire, int quantite) {
        return new LigneCommande(elementId, nom, prixUnitaire, quantite);
    }
}
