package restaurant.metier;

/** Violation d'une règle de gestion ou saisie incorrecte. Le message est destiné à l'utilisateur. */
public class MetierException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public MetierException(String message) {
        super(message);
    }
}
