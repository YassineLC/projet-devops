package fr.biblio.statistiques.api;

import fr.biblio.statistiques.projection.LivrePopulaire;

import java.util.List;

public record Statistiques(long totalEmprunts, long enCours, long enRetard, List<LivrePopulaire> livresPopulaires) {
}
