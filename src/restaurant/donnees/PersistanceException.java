package restaurant.donnees;

public class PersistanceException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public PersistanceException(String message, Throwable cause) {
        super(message, cause);
    }
}
