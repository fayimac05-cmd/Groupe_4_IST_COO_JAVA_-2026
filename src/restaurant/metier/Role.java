package restaurant.metier;

public enum Role {
    SERVEUR("Serveur"), GERANT("Gérant");

    private final String libelle;

    Role(String libelle) { this.libelle = libelle; }

    @Override
    public String toString() { return libelle; }
}
