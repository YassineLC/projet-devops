package fr.biblio.emprunts.evenement;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@DataJpaTest
class RelaisOutboxTest {

    @Autowired
    OutboxRepository outbox;

    ExpediteurEvenements expediteur;
    RelaisOutbox relais;

    @BeforeEach
    void setUp() {
        outbox.deleteAll();
        expediteur = mock(ExpediteurEvenements.class);
        relais = new RelaisOutbox(outbox, expediteur);
    }

    private OutboxEvenement evenement(String type) {
        return outbox.save(new OutboxEvenement(type, "emprunt.enregistre.v1", "{}"));
    }

    @Test
    void relayer_publieDansLOrdreEtMarquePublie() {
        OutboxEvenement premier = evenement("EmpruntEnregistre");
        OutboxEvenement second = evenement("EmpruntRendu");

        int publies = relais.relayer();

        assertThat(publies).isEqualTo(2);
        InOrder ordre = inOrder(expediteur);
        ordre.verify(expediteur).envoyer(premier);
        ordre.verify(expediteur).envoyer(second);
        assertThat(outbox.findAll()).allSatisfy(e -> assertThat(e.getPublieLe()).isNotNull());
    }

    @Test
    void relayer_echecEnvoi_resteNonPublieEtNePasseePasAuSuivant() {
        OutboxEvenement premier = evenement("EmpruntEnregistre");
        OutboxEvenement second = evenement("EmpruntRendu");
        doThrow(new IllegalStateException("broker indisponible")).when(expediteur).envoyer(premier);

        int publies = relais.relayer();

        assertThat(publies).isZero();
        verify(expediteur, never()).envoyer(second);
        OutboxEvenement relu = outbox.findById(premier.getId()).orElseThrow();
        assertThat(relu.getPublieLe()).isNull();
        assertThat(relu.getTentatives()).isEqualTo(1);
        assertThat(relu.getDerniereErreur()).isEqualTo("broker indisponible");
    }

    @Test
    void relayer_ignoreLesEvenementsDejaPublies() {
        evenement("EmpruntEnregistre");
        relais.relayer();

        int publies = relais.relayer();

        assertThat(publies).isZero();
        verify(expediteur, org.mockito.Mockito.times(1)).envoyer(any());
    }
}
