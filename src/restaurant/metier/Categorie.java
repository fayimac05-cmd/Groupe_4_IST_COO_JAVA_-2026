package restaurant.metier;

public enum Categorie {
    PLAT("Plat"), BOISSON("Boisson"), DESSERT("Dessert");

    private final String libelle;

    Categorie(String libelle) { this.libelle = libelle; }

    @Override
    public String toString() { return libelle; }
}
