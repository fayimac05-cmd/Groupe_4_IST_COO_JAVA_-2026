package restaurant.metier;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Commande implements Serializable {
    private static final long serialVersionUID = 1L;
    public static final int REMISE_EMPORTER_POURCENT = 5;

    private final int id;
    private final LocalDateTime dateCreation;
    private TypeCommande type;
    private Integer numeroTable; // null pour une commande à emporter
    private StatutCommande statut = StatutCommande.EN_COURS;
    private LocalDateTime datePaiement;
    private final List<LigneCommande> lignes = new ArrayList<>();

    Commande(int id, LocalDateTime dateCreation) {
        this.id = id;
        this.dateCreation = dateCreation;
    }

    void definir(TypeCommande type, Integer numeroTable, List<LigneCommande> nouvellesLignes) {
        this.type = type;
        this.numeroTable = numeroTable;
        lignes.clear();
        lignes.addAll(nouvellesLignes);
    }

    void setStatut(StatutCommande statut) { this.statut = statut; }
    void setDatePaiement(LocalDateTime date) { this.datePaiement = date; }

    public long getSousTotal() {
        return lignes.stream().mapToLong(LigneCommande::getMontant).sum();
    }

    /** Remise de 5 % sur l'emporter, arrondie au franc le plus proche. */
    public long getRemise() {
        return type == TypeCommande.A_EMPORTER
                ? (getSousTotal() * REMISE_EMPORTER_POURCENT + 50) / 100 : 0;
    }

    public long getTotal() { return getSousTotal() - getRemise(); }

    /** Une commande reste active tant qu'elle n'est ni payée ni annulée. */
    public boolean isActive() {
        return statut == StatutCommande.EN_COURS || statut == StatutCommande.SERVIE;
    }

    public int getId() { return id; }
    public LocalDateTime getDateCreation() { return dateCreation; }
    public LocalDateTime getDatePaiement() { return datePaiement; }
    public TypeCommande getType() { return type; }
    public Integer getNumeroTable() { return numeroTable; }
    public StatutCommande getStatut() { return statut; }
    public List<LigneCommande> getLignes() { return Collections.unmodifiableList(lignes); }

    /** Reconstruction depuis la base de données (couche persistance). */
    public static Commande restaurer(int id, LocalDateTime creation, TypeCommande type, Integer numeroTable,
            StatutCommande statut, LocalDateTime paiement, List<LigneCommande> lignes) {
        Commande c = new Commande(id, creation);
        c.definir(type, numeroTable, lignes);
        c.setStatut(statut);
        c.setDatePaiement(paiement);
        return c;
    }
}
