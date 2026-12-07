package fr.biblio.emprunts.catalogue;

public class CatalogueIndisponibleException extends RuntimeException {

    public CatalogueIndisponibleException(Throwable cause) {
        super("Catalogue indisponible", cause);
    }
}
