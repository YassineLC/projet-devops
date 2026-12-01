package fr.biblio.emprunts.catalogue;

public class LivreInconnuException extends RuntimeException {

    public LivreInconnuException(long livreId) {
        super("Livre introuvable : " + livreId);
    }
}
