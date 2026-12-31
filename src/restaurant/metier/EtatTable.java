package restaurant.metier;

public enum EtatTable {
    LIBRE("Libre"), RESERVEE("Réservée"), OCCUPEE("Occupée");

    private final String libelle;

    EtatTable(String libelle) { this.libelle = libelle; }

    @Override
    public String toString() { return libelle; }
}
