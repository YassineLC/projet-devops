package fr.biblio.statistiques.projection;

public record LivrePopulaire(long livreId, String titre, String auteurs, String couvertureUrl, long nbEmprunts) {
}
