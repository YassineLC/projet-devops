package fr.biblio.emprunts.evenement;

import fr.biblio.emprunts.catalogue.CatalogueClient;
import fr.biblio.emprunts.catalogue.CatalogueRest;
import fr.biblio.emprunts.catalogue.DetailsLivre;
import fr.biblio.emprunts.emprunt.EmpruntRepository;
import fr.biblio.grpc.LivreInfo;
import io.grpc.Status;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import com.networknt.schema.Error;
import com.networknt.schema.SchemaRegistry;
import com.networknt.schema.SpecificationVersion;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** L'événement est écrit dans l'outbox dans la même transaction que l'emprunt (pas de double écriture). */
@SpringBootTest(properties = "evenements.relais.actif=false")
@AutoConfigureMockMvc
class OutboxEmpruntTest {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    OutboxRepository outbox;

    @Autowired
    EmpruntRepository emprunts;

    @MockitoBean
    CatalogueClient catalogue;

    @MockitoBean
    CatalogueRest catalogueRest;

    private final JsonMapper json = JsonMapper.builder().build();

    @BeforeEach
    void setUp() {
        outbox.deleteAll();
        emprunts.deleteAll();
        when(catalogueRest.details(anyLong())).thenAnswer(i -> new DetailsLivre(i.getArgument(0), "Dune",
                "Frank Herbert", "https://covers.openlibrary.org/b/id/1-L.jpg"));
        when(catalogue.reserver(1)).thenReturn(LivreInfo.newBuilder().setId(1).setTitre("Dune").build());
        when(catalogue.liberer(1)).thenReturn(LivreInfo.newBuilder().setId(1).setTitre("Dune").build());
    }

    private long emprunter() throws Exception {
        String reponse = mockMvc.perform(post("/api/emprunts").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"livreId\": 1, \"emprunteur\": \"Alice\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return json.readTree(reponse).get("id").asLong();
    }

    @Test
    void emprunter_ecritEmpruntEnregistreDansLOutbox() throws Exception {
        long empruntId = emprunter();

        List<OutboxEvenement> evenements = outbox.findAll();
        assertThat(evenements).hasSize(1);
        OutboxEvenement e = evenements.getFirst();
        assertThat(e.getEventType()).isEqualTo("EmpruntEnregistre");
        assertThat(e.getRoutingKey()).isEqualTo("emprunt.enregistre.v1");
        assertThat(e.getPublieLe()).isNull();

        JsonNode payload = json.readTree(e.getPayload());
        assertThat(UUID.fromString(payload.get("eventId").asString()).toString()).isEqualTo(e.getEventId());
        assertThat(payload.get("eventType").asString()).isEqualTo("EmpruntEnregistre");
        assertThat(payload.get("eventVersion").asInt()).isEqualTo(1);
        assertThat(payload.get("empruntId").asLong()).isEqualTo(empruntId);
        assertThat(payload.get("livreId").asLong()).isEqualTo(1);
        assertThat(payload.get("titreLivre").asString()).isEqualTo("Dune");
        assertThat(payload.get("couvertureUrl").asString()).isEqualTo("https://covers.openlibrary.org/b/id/1-L.jpg");
        assertThat(payload.has("emprunteur")).as("pas de donnée personnelle dans l'événement").isFalse();
    }

    @Test
    void rendre_ecritEmpruntRendu() throws Exception {
        long empruntId = emprunter();

        mockMvc.perform(post("/api/emprunts/{id}/retour", empruntId)).andExpect(status().isOk());

        OutboxEvenement rendu = outbox.findAll().stream()
                .filter(e -> e.getEventType().equals("EmpruntRendu")).findFirst().orElseThrow();
        assertThat(rendu.getRoutingKey()).isEqualTo("emprunt.rendu.v1");
        JsonNode payload = json.readTree(rendu.getPayload());
        assertThat(payload.get("empruntId").asLong()).isEqualTo(empruntId);
        assertThat(payload.get("dateRetour").asString()).isNotBlank();
    }

    @Test
    void empruntRefuse_aucunEvenement() throws Exception {
        when(catalogue.reserver(1)).thenThrow(Status.FAILED_PRECONDITION.asRuntimeException());

        mockMvc.perform(post("/api/emprunts").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"livreId\": 1, \"emprunteur\": \"Alice\"}"))
                .andExpect(status().isConflict());

        assertThat(outbox.count()).isZero();
    }

    private List<Error> erreursContrat(String evenement, String payload) throws IOException {
        String schema = Files.readString(Path.of("..", "contracts", "events", evenement, "v1", "schema.json"));
        return SchemaRegistry.withDefaultDialect(SpecificationVersion.DRAFT_2020_12).getSchema(schema)
                .validate(json.readTree(payload));
    }

    @Test
    void evenementsProduits_respectentLeurContratJsonSchema() throws Exception {
        long empruntId = emprunter();
        mockMvc.perform(post("/api/emprunts/{id}/retour", empruntId)).andExpect(status().isOk());

        for (OutboxEvenement e : outbox.findAll()) {
            String contrat = e.getEventType().equals("EmpruntEnregistre") ? "emprunt-enregistre" : "emprunt-rendu";
            assertThat(erreursContrat(contrat, e.getPayload())).as(e.getEventType()).isEmpty();
        }
    }

    @Test
    void outbox_porteVersionAgregatEtCorrelation() throws Exception {
        MvcResult resultat = mockMvc.perform(post("/api/emprunts").contentType(MediaType.APPLICATION_JSON)
                        .header("X-Correlation-Id", "corr-123")
                        .content("{\"livreId\": 1, \"emprunteur\": \"Alice\"}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("X-Correlation-Id", "corr-123"))
                .andReturn();
        long empruntId = json.readTree(resultat.getResponse().getContentAsString()).get("id").asLong();

        OutboxEvenement e = outbox.findAll().getFirst();
        assertThat(e.getEventVersion()).isEqualTo(1);
        assertThat(e.getAggregateId()).isEqualTo(String.valueOf(empruntId));
        assertThat(e.getCorrelationId()).isEqualTo("corr-123");
    }

    @Test
    void sansCorrelationFournie_unIdentifiantEstGenere() throws Exception {
        mockMvc.perform(post("/api/emprunts").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"livreId\": 1, \"emprunteur\": \"Alice\"}"))
                .andExpect(status().isCreated())
                .andExpect(header().exists("X-Correlation-Id"));

        assertThat(outbox.findAll().getFirst().getCorrelationId()).isNotBlank();
    }
}