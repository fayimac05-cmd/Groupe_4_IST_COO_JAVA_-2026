package restaurant.metier;

import java.io.Serializable;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/** Acteur connecté. Le mot de passe n'est jamais conservé en clair. */
public abstract class Utilisateur implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String identifiant;
    private final byte[] sel = new byte[16];
    private final byte[] empreinte;

    Utilisateur(String identifiant, String motDePasse) {
        this.identifiant = identifiant;
        new SecureRandom().nextBytes(sel);
        this.empreinte = hacher(motDePasse.toCharArray());
    }

    Utilisateur(String identifiant, byte[] sel, byte[] empreinte) {
        this.identifiant = identifiant;
        System.arraycopy(sel, 0, this.sel, 0, this.sel.length);
        this.empreinte = empreinte.clone();
    }

    /** Reconstruction depuis la base de données (couche persistance). */
    public static Utilisateur restaurer(Role role, String identifiant, byte[] sel, byte[] empreinte) {
        return role == Role.GERANT ? new Gerant(identifiant, sel, empreinte)
                : new Serveur(identifiant, sel, empreinte);
    }

    public byte[] getSel() { return sel.clone(); }
    public byte[] getEmpreinte() { return empreinte.clone(); }
    public abstract Role getTypeRole();

    boolean verifier(char[] motDePasse) {
        return MessageDigest.isEqual(empreinte, hacher(motDePasse));
    }

    private byte[] hacher(char[] motDePasse) {
        try {
            PBEKeySpec spec = new PBEKeySpec(motDePasse, sel, 65_536, 256);
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Algorithme de hachage indisponible", e);
        }
    }

    public String getIdentifiant() { return identifiant; }
    public abstract String getRole();
}
