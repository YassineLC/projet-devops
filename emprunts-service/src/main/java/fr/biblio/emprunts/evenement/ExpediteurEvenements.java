package fr.biblio.emprunts.evenement;

/** Envoie un événement au broker ; lève une exception si le broker ne confirme pas la réception. */
public interface ExpediteurEvenements {

    void envoyer(OutboxEvenement evenement);
}
