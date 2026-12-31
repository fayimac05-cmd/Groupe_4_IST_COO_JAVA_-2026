package restaurant.metier;

public class Serveur extends Utilisateur {
    private static final long serialVersionUID = 1L;

    Serveur(String identifiant, String motDePasse) { super(identifiant, motDePasse); }

    @Override
    public String getRole() { return "Serveur"; }

    Serveur(String identifiant, byte[] sel, byte[] empreinte) { super(identifiant, sel, empreinte); }

    @Override
    public Role getTypeRole() { return Role.SERVEUR; }
}
