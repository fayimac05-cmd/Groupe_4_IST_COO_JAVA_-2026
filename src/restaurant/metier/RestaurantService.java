package restaurant.metier;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.UncheckedIOException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import restaurant.donnees.Depot;

/** Applique les règles de gestion et enregistre chaque modification. */
public class RestaurantService {
    private static final long PRIX_MAX = 10_000_000;
    private static final int QUANTITE_MAX = 999;

    private final Depot depot;
    private final Clock horloge;
    private Donnees donnees;

    public RestaurantService(Depot depot) {
        this(depot, Clock.systemDefaultZone());
    }

    public RestaurantService(Depot depot, Clock horloge) {
        this.depot = depot;
        this.horloge = horloge;
        this.donnees = depot.charger();
        if (donnees == null) {
            donnees = donneesInitiales();
            depot.sauvegarder(donnees);
        }
    }

    public LocalDate aujourdhui() { return LocalDate.now(horloge); }

    // ---------- Authentification ----------
    public Utilisateur authentifier(String identifiant, char[] motDePasse) {
        if (identifiant.isBlank() || motDePasse.length == 0) {
            throw new MetierException("Saisissez l'identifiant et le mot de passe.");
        }
        return donnees.utilisateurs.stream()
                .filter(u -> u.getIdentifiant().equalsIgnoreCase(identifiant.trim()) && u.verifier(motDePasse))
                .findFirst()
                .orElseThrow(() -> new MetierException("Identifiant ou mot de passe incorrect."));
    }

    // ---------- Comptes utilisateurs ----------
    public List<Utilisateur> getUtilisateurs() {
        return donnees.utilisateurs.stream()
                .sorted(Comparator.comparing(Utilisateur::getIdentifiant, String.CASE_INSENSITIVE_ORDER))
                .collect(Collectors.toList());
    }

    public void ajouterUtilisateur(String identifiant, char[] motDePasse, Role role) {
        String propre = identifiant == null ? "" : identifiant.trim();
        if (!propre.matches("[A-Za-z0-9._-]{3,30}")) {
            throw new MetierException("Identifiant : 3 à 30 caractères (lettres sans accent, chiffres, . _ -).");
        }
        if (role == null) throw new MetierException("Choisissez un rôle.");
        verifierMotDePasse(motDePasse);
        if (donnees.utilisateurs.stream().anyMatch(u -> u.getIdentifiant().equalsIgnoreCase(propre))) {
            throw new MetierException("L'identifiant « " + propre + " » existe déjà.");
        }
        String secret = new String(motDePasse);
        modifier(() -> donnees.utilisateurs.add(
                role == Role.GERANT ? new Gerant(propre, secret) : new Serveur(propre, secret)));
    }

    public void changerMotDePasse(String identifiant, char[] motDePasse) {
        Utilisateur ancien = getUtilisateur(identifiant);
        verifierMotDePasse(motDePasse);
        String secret = new String(motDePasse);
        Utilisateur nouveau = ancien.getTypeRole() == Role.GERANT
                ? new Gerant(ancien.getIdentifiant(), secret) : new Serveur(ancien.getIdentifiant(), secret);
        modifier(() -> donnees.utilisateurs.set(donnees.utilisateurs.indexOf(ancien), nouveau));
    }

    public void supprimerUtilisateur(String identifiant, String identifiantConnecte) {
        Utilisateur u = getUtilisateur(identifiant);
        if (u.getIdentifiant().equalsIgnoreCase(identifiantConnecte)) {
            throw new MetierException("Vous ne pouvez pas supprimer votre propre compte.");
        }
        modifier(() -> donnees.utilisateurs.remove(u));
    }

    private Utilisateur getUtilisateur(String identifiant) {
        return donnees.utilisateurs.stream().filter(u -> u.getIdentifiant().equalsIgnoreCase(identifiant))
                .findFirst().orElseThrow(() -> new MetierException("Ce compte n'existe pas."));
    }

    private void verifierMotDePasse(char[] motDePasse) {
        if (motDePasse == null || motDePasse.length < 6) {
            throw new MetierException("Le mot de passe doit comporter au moins 6 caractères.");
        }
    }

    // ---------- Carte ----------
    public List<ElementCarte> getCarte() {
        return donnees.carte.stream()
                .sorted(Comparator.comparing(ElementCarte::getCategorie)
                        .thenComparing(ElementCarte::getNom, String.CASE_INSENSITIVE_ORDER))
                .collect(Collectors.toList());
    }

    public ElementCarte getElement(int id) {
        return donnees.carte.stream().filter(e -> e.getId() == id).findFirst()
                .orElseThrow(() -> new MetierException("Cet élément n'existe plus dans la carte."));
    }

    /** id null : ajout ; sinon modification. */
    public void enregistrerElement(Integer id, String nom, long prix, Categorie categorie, boolean disponible) {
        String propre = nom == null ? "" : nom.trim();
        if (propre.isEmpty()) throw new MetierException("Le nom est obligatoire.");
        if (categorie == null) throw new MetierException("La catégorie est obligatoire.");
        if (prix <= 0 || prix > PRIX_MAX) {
            throw new MetierException("Le prix doit être compris entre 1 et 10 000 000 FCFA.");
        }
        if (donnees.carte.stream().anyMatch(e -> e.getNom().equalsIgnoreCase(propre)
                && (id == null || e.getId() != id))) {
            throw new MetierException("Un élément porte déjà le nom « " + propre + " ».");
        }
        modifier(() -> {
            if (id == null) {
                donnees.carte.add(new ElementCarte(donnees.prochainElement++, propre, prix, categorie, disponible));
            } else {
                getElement(id).modifier(propre, prix, categorie, disponible);
            }
            return null;
        });
    }

    public void supprimerElement(int id) {
        ElementCarte element = getElement(id);
        boolean utilise = donnees.commandes.stream().filter(Commande::isActive)
                .flatMap(c -> c.getLignes().stream()).anyMatch(l -> l.getElementId() == id);
        if (utilise) {
            throw new MetierException("Cet élément figure dans une commande non payée.\n"
                    + "Marquez-le plutôt indisponible.");
        }
        modifier(() -> donnees.carte.remove(element));
    }

    // ---------- Tables ----------
    public List<TableRestaurant> getTables() {
        return donnees.tables.stream().sorted(Comparator.comparingInt(TableRestaurant::getNumero))
                .collect(Collectors.toList());
    }

    public TableRestaurant getTable(int numero) {
        return donnees.tables.stream().filter(t -> t.getNumero() == numero).findFirst()
                .orElseThrow(() -> new MetierException("La table " + numero + " n'existe pas."));
    }

    public void ajouterTable(int numero, int couverts) {
        verifierTable(numero, couverts);
        if (donnees.tables.stream().anyMatch(t -> t.getNumero() == numero)) {
            throw new MetierException("La table " + numero + " existe déjà.");
        }
        modifier(() -> donnees.tables.add(new TableRestaurant(numero, couverts)));
    }

    public void modifierTable(int numero, int couverts, EtatTable etat) {
        TableRestaurant table = getTable(numero);
        verifierTable(numero, couverts);
        boolean occupee = commandeActive(numero) != null;
        if (occupee && etat != EtatTable.OCCUPEE) {
            throw new MetierException("Cette table a une commande en cours : elle sera libérée au paiement.");
        }
        if (!occupee && etat == EtatTable.OCCUPEE) {
            throw new MetierException("Une table devient occupée en enregistrant une commande.");
        }
        modifier(() -> {
            table.setCouverts(couverts);
            table.setEtat(etat);
            return null;
        });
    }

    public void supprimerTable(int numero) {
        TableRestaurant table = getTable(numero);
        if (commandeActive(numero) != null) {
            throw new MetierException("Impossible de supprimer une table qui a une commande en cours.");
        }
        modifier(() -> donnees.tables.remove(table));
    }

    private void verifierTable(int numero, int couverts) {
        if (numero < 1 || numero > 999) throw new MetierException("Le numéro doit être compris entre 1 et 999.");
        if (couverts < 1 || couverts > 50) {
            throw new MetierException("Le nombre de couverts doit être compris entre 1 et 50.");
        }
    }

    /** Commande non soldée de la table, ou null. */
    public Commande commandeActive(int numeroTable) {
        return donnees.commandes.stream()
                .filter(c -> c.isActive() && c.getNumeroTable() != null && c.getNumeroTable() == numeroTable)
                .findFirst().orElse(null);
    }

    // ---------- Commandes ----------
    public List<Commande> getCommandes() {
        return donnees.commandes.stream().sorted(Comparator.comparingInt(Commande::getId).reversed())
                .collect(Collectors.toList());
    }

    public Commande getCommande(int id) {
        return donnees.commandes.stream().filter(c -> c.getId() == id).findFirst()
                .orElseThrow(() -> new MetierException("La commande n° " + id + " n'existe pas."));
    }

    /** quantites : identifiant de l'élément vers la quantité. */
    public Commande creerCommande(TypeCommande type, Integer numeroTable, Map<Integer, Integer> quantites) {
        verifierTableCommande(type, numeroTable, null);
        List<LigneCommande> lignes = construireLignes(quantites, List.of());
        return modifier(() -> {
            Commande c = new Commande(donnees.prochaineCommande++, LocalDateTime.now(horloge));
            c.definir(type, type == TypeCommande.SUR_PLACE ? numeroTable : null, lignes);
            donnees.commandes.add(c);
            if (c.getNumeroTable() != null) getTable(c.getNumeroTable()).setEtat(EtatTable.OCCUPEE);
            return c;
        });
    }

    public void modifierCommande(int id, TypeCommande type, Integer numeroTable, Map<Integer, Integer> quantites) {
        Commande c = getCommande(id);
        exigerEnCours(c);
        verifierTableCommande(type, numeroTable, c);
        List<LigneCommande> lignes = construireLignes(quantites, c.getLignes());
        modifier(() -> {
            libererTable(c);
            c.definir(type, type == TypeCommande.SUR_PLACE ? numeroTable : null, lignes);
            if (c.getNumeroTable() != null) getTable(c.getNumeroTable()).setEtat(EtatTable.OCCUPEE);
            return null;
        });
    }

    public void annulerCommande(int id) {
        Commande c = getCommande(id);
        exigerEnCours(c);
        modifier(() -> {
            c.setStatut(StatutCommande.ANNULEE);
            libererTable(c);
            return null;
        });
    }

    public void marquerServie(int id) {
        Commande c = getCommande(id);
        exigerEnCours(c);
        modifier(() -> {
            c.setStatut(StatutCommande.SERVIE);
            return null;
        });
    }

    public void marquerPayee(int id) {
        Commande c = getCommande(id);
        if (c.getStatut() != StatutCommande.SERVIE) {
            throw new MetierException("Seule une commande servie peut être marquée comme payée.");
        }
        modifier(() -> {
            c.setStatut(StatutCommande.PAYEE);
            c.setDatePaiement(LocalDateTime.now(horloge));
            libererTable(c);
            return null;
        });
    }

    private void exigerEnCours(Commande c) {
        if (c.getStatut() != StatutCommande.EN_COURS) {
            throw new MetierException("La commande n° " + c.getId() + " est « " + c.getStatut()
                    + " » : elle ne peut plus être modifiée, annulée ni servie.");
        }
    }

    private void libererTable(Commande c) {
        if (c.getNumeroTable() != null) getTable(c.getNumeroTable()).setEtat(EtatTable.LIBRE);
    }

    private void verifierTableCommande(TypeCommande type, Integer numero, Commande actuelle) {
        if (type == null) throw new MetierException("Choisissez le type de commande.");
        if (type == TypeCommande.A_EMPORTER) return;
        if (numero == null) throw new MetierException("Choisissez une table pour une commande sur place.");
        getTable(numero);
        Commande occupante = commandeActive(numero);
        if (occupante != null && occupante != actuelle) {
            throw new MetierException("La table " + numero + " a déjà une commande en cours.");
        }
    }

    private List<LigneCommande> construireLignes(Map<Integer, Integer> quantites, List<LigneCommande> anciennes) {
        if (quantites == null || quantites.isEmpty()) {
            throw new MetierException("Une commande doit comporter au moins une ligne.");
        }
        List<LigneCommande> lignes = new ArrayList<>();
        quantites.forEach((id, quantite) -> {
            if (quantite == null || quantite < 1 || quantite > QUANTITE_MAX) {
                throw new MetierException("La quantité doit être comprise entre 1 et " + QUANTITE_MAX + ".");
            }
            LigneCommande ancienne = anciennes.stream().filter(l -> l.getElementId() == id)
                    .findFirst().orElse(null);
            // Une ligne déjà commandée peut être conservée ou réduite, jamais augmentée si indisponible.
            if (ancienne != null && quantite <= ancienne.getQuantite()) {
                lignes.add(new LigneCommande(id, ancienne.getNom(), ancienne.getPrixUnitaire(), quantite));
                return;
            }
            ElementCarte e = getElement(id);
            if (!e.isDisponible()) {
                throw new MetierException("« " + e.getNom() + " » est indisponible et ne peut pas être commandé.");
            }
            long prix = ancienne != null ? ancienne.getPrixUnitaire() : e.getPrix();
            lignes.add(new LigneCommande(id, e.getNom(), prix, quantite));
        });
        return lignes;
    }

    // ---------- Recettes et statistiques (commandes payées, à la date du paiement) ----------
    public List<Commande> commandesPayees(LocalDate debut, LocalDate fin) {
        if (debut == null || fin == null) throw new MetierException("Les deux dates sont obligatoires.");
        if (fin.isBefore(debut)) throw new MetierException("La date de fin précède la date de début.");
        return donnees.commandes.stream()
                .filter(c -> c.getStatut() == StatutCommande.PAYEE)
                .filter(c -> {
                    LocalDate jour = c.getDatePaiement().toLocalDate();
                    return !jour.isBefore(debut) && !jour.isAfter(fin);
                })
                .collect(Collectors.toList());
    }

    public long recette(LocalDate debut, LocalDate fin) {
        return commandesPayees(debut, fin).stream().mapToLong(Commande::getTotal).sum();
    }

    public Map<LocalDate, Long> chiffreAffairesParJour(LocalDate debut, LocalDate fin) {
        Map<LocalDate, Long> parJour = new TreeMap<>();
        for (Commande c : commandesPayees(debut, fin)) {
            parJour.merge(c.getDatePaiement().toLocalDate(), c.getTotal(), Long::sum);
        }
        return parJour;
    }

    /** Quantités vendues par élément, de la plus forte à la plus faible. */
    public Map<String, Integer> elementsLesPlusCommandes(LocalDate debut, LocalDate fin) {
        Map<String, Integer> totaux = new TreeMap<>();
        for (Commande c : commandesPayees(debut, fin)) {
            for (LigneCommande l : c.getLignes()) totaux.merge(l.getNom(), l.getQuantite(), Integer::sum);
        }
        return totaux.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue, (a, b) -> a, LinkedHashMap::new));
    }

    // ---------- Interne ----------
    /** Enregistre la modification ; en cas d'échec, revient à l'état précédent. */
    private <T> T modifier(Supplier<T> action) {
        byte[] avant = copier(donnees);
        try {
            T resultat = action.get();
            depot.sauvegarder(donnees);
            return resultat;
        } catch (RuntimeException e) {
            donnees = relire(avant);
            throw e;
        }
    }

    private static byte[] copier(Donnees d) {
        try (ByteArrayOutputStream octets = new ByteArrayOutputStream();
                ObjectOutputStream sortie = new ObjectOutputStream(octets)) {
            sortie.writeObject(d);
            sortie.flush();
            return octets.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static Donnees relire(byte[] octets) {
        try (ObjectInputStream entree = new ObjectInputStream(new ByteArrayInputStream(octets))) {
            return (Donnees) entree.readObject();
        } catch (IOException | ClassNotFoundException e) {
            throw new IllegalStateException(e);
        }
    }

    private static Donnees donneesInitiales() {
        Donnees d = new Donnees();
        d.utilisateurs.add(new Gerant("gerant", "gerant123"));
        d.utilisateurs.add(new Serveur("serveur", "serveur123"));
        Object[][] carte = {
            {"Riz gras au poulet", 2500L, Categorie.PLAT}, {"Tô sauce gombo", 1500L, Categorie.PLAT},
            {"Poulet bicyclette grillé", 4500L, Categorie.PLAT}, {"Poisson braisé et alloco", 3500L, Categorie.PLAT},
            {"Jus de bissap", 500L, Categorie.BOISSON}, {"Jus de gingembre", 500L, Categorie.BOISSON},
            {"Eau minérale 1,5 L", 600L, Categorie.BOISSON}, {"Dèguè", 700L, Categorie.DESSERT},
            {"Salade de fruits", 1000L, Categorie.DESSERT}};
        for (Object[] l : carte) {
            d.carte.add(new ElementCarte(d.prochainElement++, (String) l[0], (Long) l[1], (Categorie) l[2], true));
        }
        int[] couverts = {2, 2, 4, 4, 4, 6, 6, 8};
        for (int i = 0; i < couverts.length; i++) d.tables.add(new TableRestaurant(i + 1, couverts[i]));
        return d;
    }
}
