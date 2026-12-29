package flores.eternas.backend.controller;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import flores.eternas.backend.dto.CrearPedidoRequest;
import flores.eternas.backend.dto.EstadoPagoDTO;
import flores.eternas.backend.dto.PedidoRequestDTO;
import flores.eternas.backend.dto.WompiIniciarResponse;
import flores.eternas.backend.exception.StockInsuficienteException;
import flores.eternas.backend.exception.ValidacionException;
import flores.eternas.backend.model.Pedido;
import flores.eternas.backend.services.PedidoService;
import flores.eternas.backend.services.ReservaInsumoService;
import flores.eternas.backend.services.ReservaStockService;
import flores.eternas.backend.services.WompiService;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Controlador REST para integración con Wompi Web Checkout.
 * @author demonicp
 */
@RestController
@RequestMapping("/api/pagos/wompi")
public class WompiController {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(WompiController.class);

    private final WompiService wompiService;
    private final PedidoService pedidoService;
    private final ReservaStockService reservaStockService;
    private final ReservaInsumoService reservaInsumoService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public WompiController(WompiService wompiService,
                           PedidoService pedidoService,
                           ReservaStockService reservaStockService,
                           ReservaInsumoService reservaInsumoService) {
        this.wompiService = wompiService;
        this.pedidoService = pedidoService;
        this.reservaStockService = reservaStockService;
        this.reservaInsumoService = reservaInsumoService;
    }

    /**
     * Inicia un pago Wompi para un pedido personalizado.
     * @param request datos del pedido (flores, adiciones, datos del cliente)
     * @return respuesta con datos para construir el formulario de Wompi
     * @author demonicp
     */
    @PostMapping("/iniciar")
    public ResponseEntity<?> iniciarPago(@Valid @RequestBody CrearPedidoRequest request) {
        try {
            Pedido pedido = pedidoService.crearPedidoPersonalizadoPendiente(request);
            WompiIniciarResponse response = wompiService.iniciarPago(
                    pedido.getId(), "PRIMER_PAGO", request.getResponseUrl(), request.isPagoCompleto());
            return ResponseEntity.ok(response);
        } catch (StockInsuficienteException e) {
            return respuestaStockInsuficiente(e);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", mensajeSeguro(e)));
        }
    }

    /**
     * Inicia un pago Wompi para un pedido desde el carrito (rápido).
     * Acepta ramos predefinidos y flores personalizadas.
     * @param request datos del pedido (items, flores personalizadas, datos del cliente)
     * @return respuesta con datos para construir el formulario de Wompi
     * @author esteban
     */
    @PostMapping("/iniciar-rapido")
    public ResponseEntity<?> iniciarPagoRapido(@Valid @RequestBody PedidoRequestDTO request) {
        Pedido pedido = null;
        try {
            pedido = pedidoService.crearPedidoPendiente(request);
            WompiIniciarResponse response = wompiService.iniciarPago(
                    pedido.getId(), "PRIMER_PAGO", request.getResponseUrl(), true);
            return ResponseEntity.ok(response);
        } catch (StockInsuficienteException e) {
            return respuestaStockInsuficiente(e);
        } catch (ValidacionException | EntityNotFoundException e) {
            liberarSiFueCreado(pedido);
            return ResponseEntity.badRequest().body(Map.of("error", mensajeSeguro(e)));
        } catch (Exception e) {
            liberarSiFueCreado(pedido);
            log.error("Error iniciando pago Wompi", e);
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(Map.of("error", "No fue posible iniciar el pago. Intenta nuevamente."));
        }
    }

    /**
     * Recibe el webhook de Wompi con la actualización del estado de una transacción.
     * Wompi envía la firma dentro del body en el campo signature.checksum,
     * calculada como SHA256 de la concatenación de los valores de signature.properties.
     * @param rawBody cuerpo crudo del webhook (JSON)
     * @return confirmación de recepción
     * @author demonicp
     */
    @PostMapping("/webhook")
    public ResponseEntity<String> webhook(@RequestBody String rawBody) {
        try {
            Map<String, Object> payload = objectMapper.readValue(rawBody, new TypeReference<Map<String, Object>>() {});

            if (!wompiService.validarFirmaWebhook(payload)) {
                log.warn("Webhook rechazado: firma inválida");
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Firma invalida");
            }

            Map<String, Object> data = (Map<String, Object>) payload.get("data");
            Map<String, Object> transaction = data != null ? (Map<String, Object>) data.get("transaction") : null;
            if (transaction == null) {
                return ResponseEntity.badRequest().body("Evento invalido");
            }

            WompiService.WompiTransaction tx = new WompiService.WompiTransaction();
            Object eventId = payload.get("id");
            tx.setEventId(eventId != null && !eventId.toString().isBlank()
                    ? eventId.toString()
                    : hash(rawBody));
            tx.setId((String) transaction.get("id"));
            tx.setReference((String) transaction.get("reference"));
            tx.setStatus((String) transaction.get("status"));
            tx.setCurrency((String) transaction.get("currency"));
            if (transaction.get("amount_in_cents") instanceof Number) {
                tx.setAmountInCents(((Number) transaction.get("amount_in_cents")).longValue());
            }
            boolean procesado = wompiService.procesarWebhook(tx);
            if (!procesado) {
                return ResponseEntity.badRequest().body("Evento invalido");
            }
            return ResponseEntity.ok("OK");
        } catch (Exception e) {
            log.error("Error procesando webhook Wompi", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Error procesando webhook");
        }
    }

    /**
     * Consulta el estado real del pago de un pedido para la página de resultado.
     * @param pedidoId ID del pedido
     * @return estado de pago actualizado
     * @author santiago
     */
    @GetMapping("/estado/{pedidoId}")
    public ResponseEntity<?> estadoPago(@PathVariable Long pedidoId) {
        try {
            EstadoPagoDTO estado = wompiService.obtenerEstadoPago(pedidoId);
            return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(estado);
        } catch (EntityNotFoundException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "Pedido no encontrado"));
        }
    }

    /**
     * Consulta el estado real del pago de un pedido usando su token público.
     * @param token token de pago del pedido
     * @return estado de pago actualizado
     * @author santiago
     */
    @GetMapping("/estado/token/{token}")
    public ResponseEntity<?> estadoPagoPorToken(@PathVariable String token) {
        try {
            EstadoPagoDTO estado = wompiService.obtenerEstadoPagoPorToken(token);
            return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(estado);
        } catch (EntityNotFoundException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "Pedido no encontrado"));
        }
    }

    private ResponseEntity<Map<String, Object>> respuestaStockInsuficiente(StockInsuficienteException e) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("codigo", StockInsuficienteException.CODIGO);
        body.put("mensaje", e.getMessage());
        body.put("detalles", e.getDetalles());
        return ResponseEntity.status(HttpStatus.CONFLICT).body(body);
    }

    private void liberarSiFueCreado(Pedido pedido) {
        if (pedido == null || pedido.getId() == null) {
            return;
        }
        try {
            reservaStockService.liberarReservasPedido(pedido.getId(), "Creación de pago fallida");
            reservaInsumoService.liberarReservasPedido(pedido.getId(), "Creación de pago fallida");
        } catch (Exception ex) {
            log.error("No se pudieron liberar las reservas del pedido {}; el job de vencimiento lo hará", pedido.getId(), ex);
        }
    }

    private String mensajeSeguro(Exception e) {
        String mensaje = e.getMessage();
        return mensaje != null && !mensaje.isBlank() ? mensaje : "No fue posible procesar la solicitud.";
    }

    private String hash(String value) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] bytes = md.digest(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (byte b : bytes) {
                hex.append(String.format("%02x", b));
            }
            return hex.toString();
        } catch (Exception e) {
            throw new IllegalStateException("No se pudo calcular hash del evento", e);
        }
    }
}
