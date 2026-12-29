package flores.eternas.backend.services;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Job programado que expira reservas de ramos e insumos vencidas como red de seguridad.
 * @author santiago
 */
@Component
public class ReservaStockExpirationJob {

    private static final Logger log = LoggerFactory.getLogger(ReservaStockExpirationJob.class);

    private final ReservaStockService reservaStockService;
    private final ReservaInsumoService reservaInsumoService;

    public ReservaStockExpirationJob(ReservaStockService reservaStockService,
                                     ReservaInsumoService reservaInsumoService) {
        this.reservaStockService = reservaStockService;
        this.reservaInsumoService = reservaInsumoService;
    }

    @Scheduled(
            initialDelayString = "${stock.reserva.expiracion-inicial-ms:60000}",
            fixedDelayString = "${stock.reserva.expiracion-intervalo-ms:300000}")
    public void expirarReservasVencidas() {
        int expiradasRamos = reservaStockService.expirarReservasVencidas();
        if (expiradasRamos > 0) {
            log.info("Se expiraron {} reservas de stock vencidas", expiradasRamos);
        }
        int expiradasInsumos = reservaInsumoService.expirarReservasVencidas();
        if (expiradasInsumos > 0) {
            log.info("Se expiraron {} reservas de insumos vencidas", expiradasInsumos);
        }
    }
}
