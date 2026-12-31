package restaurant.metier;

import java.io.Serializable;

public class TableRestaurant implements Serializable {
    private static final long serialVersionUID = 1L;

    private final int numero;
    private int couverts;
    private EtatTable etat = EtatTable.LIBRE;

    TableRestaurant(int numero, int couverts) {
        this.numero = numero;
        this.couverts = couverts;
    }

    void setCouverts(int couverts) { this.couverts = couverts; }
    void setEtat(EtatTable etat) { this.etat = etat; }

    public int getNumero() { return numero; }
    public int getCouverts() { return couverts; }
    public EtatTable getEtat() { return etat; }

    @Override
    public String toString() { return "Table " + numero + " (" + couverts + " couverts)"; }

    /** Reconstruction depuis la base de données (couche persistance). */
    public static TableRestaurant restaurer(int numero, int couverts, EtatTable etat) {
        TableRestaurant t = new TableRestaurant(numero, couverts);
        t.setEtat(etat);
        return t;
    }
}
