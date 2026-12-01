package fr.biblio.emprunts.catalogue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class CatalogueRestTest {

    MockRestServiceServer serveur;
    CatalogueRest catalogue;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        serveur = MockRestServiceServer.bindTo(builder).build();
        catalogue = new CatalogueRest(builder, "http://catalogue-service:8080");
    }

    @Test
    void details_livreExistant() {
        serveur.expect(requestTo("http://catalogue-service:8080/api/livres/7"))
                .andRespond(withSuccess("""
                        {"id": 7, "titre": "Dune", "auteurs": "Frank Herbert",
                         "couvertureUrl": "https://covers.openlibrary.org/b/id/1-L.jpg", "exemplairesDisponibles": 2}
                        """, MediaType.APPLICATION_JSON));

        DetailsLivre livre = catalogue.details(7);

        assertThat(livre.id()).isEqualTo(7);
        assertThat(livre.titre()).isEqualTo("Dune");
        assertThat(livre.auteurs()).isEqualTo("Frank Herbert");
        assertThat(livre.couvertureUrl()).isEqualTo("https://covers.openlibrary.org/b/id/1-L.jpg");
    }

    @Test
    void details_livreInconnu() {
        serveur.expect(requestTo("http://catalogue-service:8080/api/livres/99"))
                .andRespond(withStatus(HttpStatus.NOT_FOUND));

        assertThatThrownBy(() -> catalogue.details(99)).isInstanceOf(LivreInconnuException.class);
    }

    @Test
    void details_catalogueEnPanne() {
        serveur.expect(requestTo("http://catalogue-service:8080/api/livres/7")).andRespond(withServerError());

        assertThatThrownBy(() -> catalogue.details(7)).isInstanceOf(CatalogueIndisponibleException.class);
    }
}
