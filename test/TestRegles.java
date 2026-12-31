import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import restaurant.donnees.DepotFichier;
import restaurant.metier.*;

/** Vérifie les règles de gestion sans interface graphique. */
public class TestRegles {
    static int ok = 0;

    public static void main(String[] args) throws Exception {
        Path f = Files.createTempDirectory("resto").resolve("d.dat");
        RestaurantService s = new RestaurantService(new DepotFichier(f));
        Map<Integer, Integer> panier = Map.of(1, 2, 5, 1); // 2 x 2500 + 1 x 500

        Commande c = s.creerCommande(TypeCommande.SUR_PLACE, 1, panier);
        verifier(c.getTotal() == 5500, "total sur place");
        verifier(s.getTable(1).getEtat() == EtatTable.OCCUPEE, "table occupée");
        refuse(() -> s.creerCommande(TypeCommande.SUR_PLACE, 1, panier), "R1 : une seule commande par table");
        refuse(() -> s.creerCommande(TypeCommande.A_EMPORTER, null, Map.of()), "R2 : au moins une ligne");

        ElementCarte e = s.getElement(2);
        s.enregistrerElement(2, e.getNom(), e.getPrix(), e.getCategorie(), false);
        refuse(() -> s.creerCommande(TypeCommande.A_EMPORTER, null, Map.of(2, 1)), "R3 : indisponible");

        refuse(() -> s.marquerPayee(c.getId()), "payer avant de servir");
        s.marquerServie(c.getId());
        refuse(() -> s.modifierCommande(c.getId(), TypeCommande.SUR_PLACE, 1, panier), "R4 : pas de modification");
        refuse(() -> s.annulerCommande(c.getId()), "R4 : pas d'annulation");
        refuse(() -> s.creerCommande(TypeCommande.SUR_PLACE, 1, panier), "R1 : servie non payée");
        s.marquerPayee(c.getId());
        verifier(s.getTable(1).getEtat() == EtatTable.LIBRE, "R1 : table libérée");

        Commande emporter = s.creerCommande(TypeCommande.A_EMPORTER, null, panier);
        verifier(emporter.getRemise() == 275 && emporter.getTotal() == 5225, "R5 : remise 5 %");
        s.marquerServie(emporter.getId());
        s.marquerPayee(emporter.getId());

        Commande annulee = s.creerCommande(TypeCommande.SUR_PLACE, 2, panier);
        s.annulerCommande(annulee.getId());
        verifier(s.getTable(2).getEtat() == EtatTable.LIBRE, "annulation libère la table");
        verifier(s.recette(s.aujourdhui(), s.aujourdhui()) == 10725, "recette du jour");
        verifier(s.elementsLesPlusCommandes(s.aujourdhui(), s.aujourdhui()).values().iterator().next() == 4,
                "statistiques");

        RestaurantService relu = new RestaurantService(new DepotFichier(f));
        verifier(relu.getCommandes().size() == 3 && !relu.getElement(2).isDisponible(), "rechargement");
        verifier(relu.authentifier("gerant", "gerant123".toCharArray()) instanceof Gerant, "connexion");
        refuse(() -> relu.authentifier("gerant", "faux".toCharArray()), "mauvais mot de passe");
        relu.ajouterUtilisateur("awa", "secret12".toCharArray(), Role.SERVEUR);
        refuse(() -> relu.ajouterUtilisateur("AWA", "secret12".toCharArray(), Role.SERVEUR), "doublon");
        refuse(() -> relu.supprimerUtilisateur("gerant", "gerant"), "propre compte");
        relu.changerMotDePasse("awa", "nouveau12".toCharArray());
        verifier(new RestaurantService(new DepotFichier(f))
                .authentifier("awa", "nouveau12".toCharArray()) instanceof Serveur, "nouveau compte relu");
        System.out.println(ok + " vérifications réussies");
    }

    static void verifier(boolean condition, String nom) {
        if (!condition) throw new AssertionError(nom);
        ok++;
    }

    static void refuse(Runnable r, String nom) {
        try {
            r.run();
        } catch (MetierException attendu) {
            ok++;
            return;
        }
        throw new AssertionError("devait être refusé : " + nom);
    }
}
