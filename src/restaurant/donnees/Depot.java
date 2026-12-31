package restaurant.donnees;

import restaurant.metier.Donnees;

/** Contrat de persistance : la couche métier ignore le format de stockage. */
public interface Depot {
    /** Retourne les données enregistrées, ou null au premier lancement. */
    Donnees charger();

    void sauvegarder(Donnees donnees);
}
