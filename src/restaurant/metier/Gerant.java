package restaurant.metier;

public class Gerant extends Utilisateur {
    private static final long serialVersionUID = 1L;

    Gerant(String identifiant, String motDePasse) { super(identifiant, motDePasse); }

    @Override
    public String getRole() { return "Gérant"; }

    Gerant(String identifiant, byte[] sel, byte[] empreinte) { super(identifiant, sel, empreinte); }

    @Override
    public Role getTypeRole() { return Role.GERANT; }
}
