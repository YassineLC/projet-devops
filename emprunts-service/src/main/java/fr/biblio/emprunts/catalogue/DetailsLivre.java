package fr.biblio.emprunts.catalogue;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** Détails d'un livre lus en REST sur le catalogue. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record DetailsLivre(long id, String titre, String auteurs, String couvertureUrl) {
}
