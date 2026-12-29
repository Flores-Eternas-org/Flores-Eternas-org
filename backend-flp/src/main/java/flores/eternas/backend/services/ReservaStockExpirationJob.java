package flores.eternas.backend.services;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Job programado que expira reservas de stock vencidas como red de seguridad.
 * @author santiago
 */
@Component
public class ReservaStockExpirationJob {

    private static final Logger log = LoggerFactory.getLogger(ReservaStockExpirationJob.class);

    private final ReservaStockService reservaStockService;

    public ReservaStockExpirationJob(ReservaStockService reservaStockService) {
        this.reservaStockService = reservaStockService;
    }

    @Scheduled(
            initialDelayString = "${stock.reserva.expiracion-inicial-ms:60000}",
            fixedDelayString = "${stock.reserva.expiracion-intervalo-ms:300000}")
    public void expirarReservasVencidas() {
        int expiradas = reservaStockService.expirarReservasVencidas();
        if (expiradas > 0) {
            log.info("Se expiraron {} reservas de stock vencidas", expiradas);
        }
    }
}
