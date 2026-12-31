package restaurant.metier;

public enum TypeCommande {
    SUR_PLACE("Sur place"), A_EMPORTER("À emporter");

    private final String libelle;

    TypeCommande(String libelle) { this.libelle = libelle; }

    @Override
    public String toString() { return libelle; }
}
