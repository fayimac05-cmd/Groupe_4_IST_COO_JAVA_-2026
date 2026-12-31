package restaurant.presentation;

import java.awt.BorderLayout;
import javax.swing.BorderFactory;
import javax.swing.JPanel;

/** Base des écrans : chacun se rafraîchit quand on l'affiche. */
abstract class Ecran extends JPanel {
    private static final long serialVersionUID = 1L;

    Ecran() {
        super(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
    }

    abstract void actualiser();
}
