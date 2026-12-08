package fr.biblio.emprunts.evenement;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

/**
 * Identifiant de corrélation d'une requête : X-Correlation-Id fourni par l'appelant, sinon
 * x-request-id posé par la gateway Istio, sinon généré. Il est mis dans les logs (MDC),
 * renvoyé dans la réponse et recopié dans l'outbox puis dans le message RabbitMQ.
 */
@Component
public class FiltreCorrelation extends OncePerRequestFilter {

    public static final String ENTETE = "X-Correlation-Id";
    public static final String CLE_MDC = "correlationId";

    @Override
    protected void doFilterInternal(HttpServletRequest requete, HttpServletResponse reponse, FilterChain chaine)
            throws ServletException, IOException {
        String correlation = premierRenseigne(requete.getHeader(ENTETE), requete.getHeader("x-request-id"));
        MDC.put(CLE_MDC, correlation);
        reponse.setHeader(ENTETE, correlation);
        try {
            chaine.doFilter(requete, reponse);
        } finally {
            MDC.remove(CLE_MDC);
        }
    }

    private static String premierRenseigne(String... valeurs) {
        for (String valeur : valeurs) {
            if (valeur != null && !valeur.isBlank() && valeur.length() <= 100) {
                return valeur;
            }
        }
        return UUID.randomUUID().toString();
    }
}
