package fr.biblio.statistiques.projection;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDate;

/**
 * Vue locale d'un emprunt, construite uniquement à partir des événements reçus (CQRS).
 * La source de vérité reste emprunts-service ; cette copie sert les requêtes de statistiques.
 */
@Entity
@Table(name = "emprunt_vue")
public class EmpruntVue {

    @Id
    private Long empruntId;

    private long livreId;
    private String titre;
    private String auteurs;
    private String couvertureUrl;
    private LocalDate dateEmprunt;
    private LocalDate dateRetourPrevue;
    private LocalDate dateRetour;

    /** Faux tant que seul EmpruntRendu est arrivé (événements reçus dans le désordre). */
    private boolean enregistre;

    protected EmpruntVue() {
    }

    private EmpruntVue(long empruntId, long livreId) {
        this.empruntId = empruntId;
        this.livreId = livreId;
    }

    public static EmpruntVue enregistre(long empruntId, long livreId, String titre, String auteurs, String couvertureUrl,
                                        LocalDate dateEmprunt, LocalDate dateRetourPrevue) {
        EmpruntVue vue = new EmpruntVue(empruntId, livreId);
        vue.completer(titre, auteurs, couvertureUrl, dateEmprunt, dateRetourPrevue);
        return vue;
    }

    static EmpruntVue partielle(long empruntId, long livreId) {
        return new EmpruntVue(empruntId, livreId);
    }

    void completer(String titre, String auteurs, String couvertureUrl, LocalDate dateEmprunt, LocalDate dateRetourPrevue) {
        this.titre = titre;
        this.auteurs = auteurs;
        this.couvertureUrl = couvertureUrl;
        this.dateEmprunt = dateEmprunt;
        this.dateRetourPrevue = dateRetourPrevue;
        this.enregistre = true;
    }

    public void rendre(LocalDate date) {
        this.dateRetour = date;
    }

    public Long getEmpruntId() { return empruntId; }
    public long getLivreId() { return livreId; }
    public String getTitre() { return titre; }
    public String getAuteurs() { return auteurs; }
    public String getCouvertureUrl() { return couvertureUrl; }
    public LocalDate getDateEmprunt() { return dateEmprunt; }
    public LocalDate getDateRetourPrevue() { return dateRetourPrevue; }
    public LocalDate getDateRetour() { return dateRetour; }
    public boolean isEnregistre() { return enregistre; }
}
