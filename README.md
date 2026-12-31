# Gestion de restaurant (Java Swing)

## Lancer l'application
Il faut un JDK ou un JRE **17 ou plus récent**.

- Windows : double-cliquer sur `lancer.bat`
- Linux / macOS : `sh lancer.sh`
- IDE (IntelliJ, Eclipse, NetBeans) : importer le dossier `src` comme dossier source (encodage UTF-8), puis exécuter `restaurant.Main`.

| Acteur  | Identifiant | Mot de passe | Écrans |
|---------|-------------|--------------|--------|
| Gérant  | gerant      | gerant123    | Accueil, Carte, Recettes, Statistiques, Utilisateurs |
| Serveur | serveur     | serveur123   | Accueil, Commandes, Tables |

Les données sont enregistrées dans `donnees/restaurant.dat` (sérialisation). Supprimer ce fichier réinitialise l'application.

## Utiliser MySQL (facultatif)
1. Installer et démarrer MySQL (MySQL Community Server, ou XAMPP).
2. Télécharger MySQL Connector/J (archive « Platform Independent »), copier le fichier `.jar` dans un dossier `lib` à côté de `restaurant.jar` et le renommer `mysql-connector-j.jar`.
3. Copier `base.properties.exemple` en `base.properties` et y mettre votre mot de passe MySQL.
4. Relancer l'application. La base et les tables sont créées automatiquement, et les données du fichier local y sont recopiées la première fois.

Sans `base.properties`, l'application utilise le fichier local. Dans un IDE, ajouter aussi le connecteur aux bibliothèques du projet.
La base doit être utilisée par un seul poste à la fois.

## Architecture
| Package | Rôle |
|---------|------|
| `restaurant.presentation` | fenêtres et formulaires Swing |
| `restaurant.metier` | classes du domaine et règles de gestion (`RestaurantService`) |
| `restaurant.donnees` | persistance (interface `Depot`, classes `DepotFichier` et `DepotMySQL`) |

## Diagramme de classes (domaine)
```mermaid
classDiagram
    Utilisateur <|-- Serveur
    Utilisateur <|-- Gerant
    Commande "1" *-- "1..*" LigneCommande
    Commande "0..*" --> "0..1" TableRestaurant : concerne
    LigneCommande "0..*" --> "1" ElementCarte : référence
    ElementCarte --> Categorie
    TableRestaurant --> EtatTable
    Commande --> TypeCommande
    Commande --> StatutCommande
    class Utilisateur { <<abstract>> -identifiant +getRole() }
    class ElementCarte { -id -nom -prix -categorie -disponible }
    class TableRestaurant { -numero -couverts -etat }
    class Commande { -id -dateCreation -datePaiement -type -statut +getSousTotal() +getRemise() +getTotal() }
    class LigneCommande { -nom -prixUnitaire -quantite +getMontant() }
```

## Règles de gestion
| Règle | Où dans le code |
|-------|-----------------|
| 1. Une commande en cours par table, libérée au paiement | `verifierTableCommande`, `marquerPayee` |
| 2. Au moins une ligne | `construireLignes` |
| 3. Élément indisponible non commandable | `construireLignes` |
| 4. Commande servie non modifiable ni annulable | `exigerEnCours` |
| 5. Somme des lignes, remise de 5 % à emporter | `Commande.getTotal` |

## Choix d'interprétation
- Les montants sont en FCFA, sans décimales ; la remise est arrondie au franc.
- Une table est « en cours » jusqu'au paiement, même après le service. Une annulation la libère.
- Les recettes comptent les commandes **payées**, à la date du paiement.
- Le prix est figé dans la commande : modifier la carte ne change pas les anciennes additions.
