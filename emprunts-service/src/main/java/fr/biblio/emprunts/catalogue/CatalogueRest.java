package fr.biblio.emprunts.catalogue;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/** Appels REST vers le catalogue (lecture) ; la réservation reste en gRPC. */
@Service
public class CatalogueRest {

    private final RestClient restClient;

    public CatalogueRest(RestClient.Builder builder, @Value("${catalogue.rest.url}") String url) {
        this.restClient = builder.baseUrl(url).build();
    }

    public DetailsLivre details(long livreId) {
        try {
            DetailsLivre livre = restClient.get().uri("/api/livres/{id}", livreId).retrieve().body(DetailsLivre.class);
            if (livre == null) {
                throw new CatalogueIndisponibleException(new IllegalStateException("réponse vide"));
            }
            return livre;
        } catch (HttpClientErrorException e) {
            if (e.getStatusCode() == HttpStatus.NOT_FOUND) {
                throw new LivreInconnuException(livreId);
            }
            throw new CatalogueIndisponibleException(e);
        } catch (RestClientException e) {
            throw new CatalogueIndisponibleException(e);
        }
    }
}
