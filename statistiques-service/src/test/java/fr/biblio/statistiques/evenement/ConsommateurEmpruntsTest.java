package fr.biblio.statistiques.evenement;

import fr.biblio.statistiques.projection.EvenementInvalideException;
import fr.biblio.statistiques.projection.ProjectionEmprunts;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageBuilder;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.dao.DataAccessResourceFailureException;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ConsommateurEmpruntsTest {

    ProjectionEmprunts projection;
    RabbitTemplate rabbit;
    ConsommateurEmprunts consommateur;

    @BeforeEach
    void setUp() {
        projection = mock(ProjectionEmprunts.class);
        rabbit = mock(RabbitTemplate.class);
        consommateur = new ConsommateurEmprunts(projection, rabbit);
    }

    private static Message message(String corps) {
        return MessageBuilder.withBody(corps.getBytes(StandardCharsets.UTF_8))
                .setMessageId("evt-1").setType("EmpruntEnregistre").setCorrelationId("corr-42").build();
    }

    @Test
    void evenementValide_appliqueSansFileDErreur() {
        when(projection.appliquer(anyString())).thenReturn(true);

        consommateur.recevoir(message("{}"));

        verify(rabbit, never()).send(anyString(), anyString(), any(Message.class));
    }

    @Test
    void erreurDefinitive_envoyeeDirectementEnDlqAvecLeContexte() {
        when(projection.appliquer(anyString())).thenThrow(new EvenementInvalideException("Version non supportée"));

        consommateur.recevoir(message("{\"eventVersion\": 2}"));

        ArgumentCaptor<Message> envoye = ArgumentCaptor.forClass(Message.class);
        verify(rabbit).send(eq(TopologieRabbit.DLX), eq(TopologieRabbit.DLQ), envoye.capture());
        Message dlq = envoye.getValue();
        assertThat(new String(dlq.getBody(), StandardCharsets.UTF_8)).isEqualTo("{\"eventVersion\": 2}");
        assertThat(dlq.getMessageProperties().getCorrelationId()).isEqualTo("corr-42");
        assertThat(dlq.getMessageProperties().getMessageId()).isEqualTo("evt-1");
        assertThat((String) dlq.getMessageProperties().getHeader("x-erreur-categorie")).isEqualTo("definitive");
        assertThat((String) dlq.getMessageProperties().getHeader("x-erreur-message")).isEqualTo("Version non supportée");
        assertThat((String) dlq.getMessageProperties().getHeader("x-consommateur")).isEqualTo("statistiques-service");
    }

    @Test
    void erreurPassagere_propageePourLesNouvellesTentatives() {
        when(projection.appliquer(anyString())).thenThrow(new DataAccessResourceFailureException("base indisponible"));

        assertThatThrownBy(() -> consommateur.recevoir(message("{}")))
                .isInstanceOf(DataAccessResourceFailureException.class);
        verify(rabbit, never()).send(anyString(), anyString(), any(Message.class));
    }
}
