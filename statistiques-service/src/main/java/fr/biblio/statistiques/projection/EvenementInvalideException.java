package fr.biblio.statistiques.projection;

/** Message illisible ou hors contrat : il finira dans la file d'erreur (DLQ) pour analyse. */
public class EvenementInvalideException extends RuntimeException {

    public EvenementInvalideException(String message) {
        super(message);
    }
}
