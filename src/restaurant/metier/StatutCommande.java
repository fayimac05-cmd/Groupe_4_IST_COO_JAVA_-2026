package restaurant.metier;

public enum StatutCommande {
    EN_COURS("En cours"), SERVIE("Servie"), PAYEE("Payée"), ANNULEE("Annulée");

    private final String libelle;

    StatutCommande(String libelle) { this.libelle = libelle; }

    @Override
    public String toString() { return libelle; }
}
