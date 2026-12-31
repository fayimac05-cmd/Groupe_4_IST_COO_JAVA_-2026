package restaurant.donnees;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import restaurant.metier.*;

/**
 * Persistance dans MySQL (JDBC). Chaque sauvegarde réécrit les tables dans une seule transaction :
 * convient à une application utilisée sur un seul poste à la fois.
 */
public class DepotMySQL implements Depot {
    private static final String[] SCHEMA = {
        "CREATE TABLE IF NOT EXISTS utilisateur (identifiant VARCHAR(30) PRIMARY KEY, role VARCHAR(10) NOT NULL,"
                + " sel VARBINARY(16) NOT NULL, empreinte VARBINARY(32) NOT NULL)",
        "CREATE TABLE IF NOT EXISTS element_carte (id INT PRIMARY KEY, nom TEXT NOT NULL, prix BIGINT NOT NULL,"
                + " categorie VARCHAR(10) NOT NULL, disponible BOOLEAN NOT NULL)",
        "CREATE TABLE IF NOT EXISTS table_restaurant (numero INT PRIMARY KEY, couverts INT NOT NULL,"
                + " etat VARCHAR(10) NOT NULL)",
        "CREATE TABLE IF NOT EXISTS commande (id INT PRIMARY KEY, date_creation DATETIME(6) NOT NULL,"
                + " date_paiement DATETIME(6), type VARCHAR(12) NOT NULL, numero_table INT,"
                + " statut VARCHAR(10) NOT NULL)",
        "CREATE TABLE IF NOT EXISTS ligne_commande (commande_id INT NOT NULL, rang INT NOT NULL,"
                + " element_id INT NOT NULL, nom TEXT NOT NULL, prix_unitaire BIGINT NOT NULL,"
                + " quantite INT NOT NULL, PRIMARY KEY (commande_id, rang),"
                + " FOREIGN KEY (commande_id) REFERENCES commande(id))",
        "CREATE TABLE IF NOT EXISTS compteur (nom VARCHAR(20) PRIMARY KEY, valeur INT NOT NULL)"};

    private final String url;
    private final String utilisateur;
    private final String motDePasse;

    public DepotMySQL(String url, String utilisateur, String motDePasse) {
        this.url = url;
        this.utilisateur = utilisateur;
        this.motDePasse = motDePasse;
        try (Connection c = connexion(); Statement s = c.createStatement()) {
            for (String requete : SCHEMA) s.execute(requete);
        } catch (SQLException e) {
            throw erreur("Connexion à MySQL impossible.", e);
        }
    }

    private Connection connexion() throws SQLException {
        return DriverManager.getConnection(url, utilisateur, motDePasse);
    }

    private static PersistanceException erreur(String message, SQLException e) {
        return new PersistanceException(message + "\nVérifiez que MySQL est démarré, le fichier base.properties"
                + "\net la présence de lib/mysql-connector-j.jar.\n\nDétail : " + e.getMessage(), e);
    }

    @Override
    public Donnees charger() {
        try (Connection c = connexion(); Statement s = c.createStatement()) {
            // Une seule transaction : lecture cohérente de toutes les tables.
            c.setAutoCommit(false);
            List<Utilisateur> utilisateurs = new ArrayList<>();
            try (ResultSet r = s.executeQuery("SELECT * FROM utilisateur")) {
                while (r.next()) {
                    utilisateurs.add(Utilisateur.restaurer(Role.valueOf(r.getString("role")),
                            r.getString("identifiant"), r.getBytes("sel"), r.getBytes("empreinte")));
                }
            }
            if (utilisateurs.isEmpty()) return null; // base neuve

            List<ElementCarte> carte = new ArrayList<>();
            try (ResultSet r = s.executeQuery("SELECT * FROM element_carte")) {
                while (r.next()) {
                    carte.add(ElementCarte.restaurer(r.getInt("id"), r.getString("nom"), r.getLong("prix"),
                            Categorie.valueOf(r.getString("categorie")), r.getBoolean("disponible")));
                }
            }
            List<TableRestaurant> tables = new ArrayList<>();
            try (ResultSet r = s.executeQuery("SELECT * FROM table_restaurant")) {
                while (r.next()) {
                    tables.add(TableRestaurant.restaurer(r.getInt("numero"), r.getInt("couverts"),
                            EtatTable.valueOf(r.getString("etat"))));
                }
            }
            Map<Integer, List<LigneCommande>> lignes = new HashMap<>();
            try (ResultSet r = s.executeQuery("SELECT * FROM ligne_commande ORDER BY commande_id, rang")) {
                while (r.next()) {
                    lignes.computeIfAbsent(r.getInt("commande_id"), k -> new ArrayList<>())
                            .add(LigneCommande.restaurer(r.getInt("element_id"), r.getString("nom"),
                                    r.getLong("prix_unitaire"), r.getInt("quantite")));
                }
            }
            List<Commande> commandes = new ArrayList<>();
            try (ResultSet r = s.executeQuery("SELECT * FROM commande ORDER BY id")) {
                while (r.next()) {
                    int id = r.getInt("id");
                    commandes.add(Commande.restaurer(id, r.getObject("date_creation", LocalDateTime.class),
                            TypeCommande.valueOf(r.getString("type")), r.getObject("numero_table", Integer.class),
                            StatutCommande.valueOf(r.getString("statut")),
                            r.getObject("date_paiement", LocalDateTime.class),
                            lignes.getOrDefault(id, List.of())));
                }
            }
            Map<String, Integer> compteurs = new HashMap<>();
            try (ResultSet r = s.executeQuery("SELECT * FROM compteur")) {
                while (r.next()) compteurs.put(r.getString("nom"), r.getInt("valeur"));
            }
            c.commit();
            return Donnees.restaurer(carte, tables, commandes, utilisateurs,
                    compteurs.get("element"), compteurs.get("commande"));
        } catch (SQLException e) {
            throw erreur("Lecture de la base impossible.", e);
        }
    }

    @Override
    public void sauvegarder(Donnees d) {
        try (Connection c = connexion()) {
            c.setAutoCommit(false);
            try {
                ecrire(c, d);
                c.commit();
            } catch (SQLException e) {
                c.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw erreur("Enregistrement impossible.", e);
        }
    }

    private void ecrire(Connection c, Donnees d) throws SQLException {
        try (Statement s = c.createStatement()) {
            for (String table : new String[] {"ligne_commande", "commande", "element_carte",
                    "table_restaurant", "utilisateur", "compteur"}) {
                s.executeUpdate("DELETE FROM " + table);
            }
        }
        for (Utilisateur u : d.getUtilisateurs()) {
            inserer(c, "utilisateur (identifiant, role, sel, empreinte)",
                    u.getIdentifiant(), u.getTypeRole().name(), u.getSel(), u.getEmpreinte());
        }
        for (ElementCarte e : d.getCarte()) {
            inserer(c, "element_carte (id, nom, prix, categorie, disponible)",
                    e.getId(), e.getNom(), e.getPrix(), e.getCategorie().name(), e.isDisponible());
        }
        for (TableRestaurant t : d.getTables()) {
            inserer(c, "table_restaurant (numero, couverts, etat)",
                    t.getNumero(), t.getCouverts(), t.getEtat().name());
        }
        for (Commande o : d.getCommandes()) {
            inserer(c, "commande (id, date_creation, date_paiement, type, numero_table, statut)",
                    o.getId(), o.getDateCreation(), o.getDatePaiement(), o.getType().name(),
                    o.getNumeroTable(), o.getStatut().name());
            int rang = 0;
            for (LigneCommande l : o.getLignes()) {
                inserer(c, "ligne_commande (commande_id, rang, element_id, nom, prix_unitaire, quantite)",
                        o.getId(), rang++, l.getElementId(), l.getNom(), l.getPrixUnitaire(), l.getQuantite());
            }
        }
        inserer(c, "compteur (nom, valeur)", "element", d.getProchainElement());
        inserer(c, "compteur (nom, valeur)", "commande", d.getProchaineCommande());
    }

    private void inserer(Connection c, String cible, Object... valeurs) throws SQLException {
        String marques = "?" + ", ?".repeat(valeurs.length - 1);
        try (PreparedStatement p = c.prepareStatement("INSERT INTO " + cible + " VALUES (" + marques + ")")) {
            for (int i = 0; i < valeurs.length; i++) p.setObject(i + 1, valeurs[i]);
            p.executeUpdate();
        }
    }
}
