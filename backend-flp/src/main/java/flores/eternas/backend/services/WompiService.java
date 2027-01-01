package flores.eternas.backend.services;

import flores.eternas.backend.dto.EstadoPagoDTO;
import flores.eternas.backend.dto.WompiIniciarResponse;
import flores.eternas.backend.exception.ValidacionException;
import flores.eternas.backend.model.EventoWompi;
import flores.eternas.backend.model.PagoPedido;
import flores.eternas.backend.model.Pedido;
import flores.eternas.backend.model.enums.Estado;
import flores.eternas.backend.repository.EventoWompiRepository;
import flores.eternas.backend.repository.PagoPedidoRepository;
import flores.eternas.backend.repository.PedidoRepository;
import jakarta.annotation.PostConstruct;
import jakarta.persistence.EntityNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Servicio de integración con Wompi Web Checkout.
 * Genera referencias de pago, firmas de integridad y procesa webhooks de forma idempotente.
 * @author demonicp
 */
@Service
public class WompiService {

    private static final Logger log = LoggerFactory.getLogger(WompiService.class);
    private static final String CURRENCY = "COP";
    private static final Set<String> ESTADOS_WOMPI_VALIDOS = Set.of("APPROVED", "DECLINED", "VOIDED", "ERROR", "PENDING");

    private final PedidoRepository pedidoRepository;
    private final EventoWompiRepository eventoWompiRepository;
    private final ReservaStockService reservaStockService;
    private final ReservaInsumoService reservaInsumoService;
    private final EmailService emailService;
    private final PagoPedidoRepository pagoPedidoRepository;

    private final String publicKey;
    private final String integritySecret;
    private final String privateKey;
    private final String eventsKey;
    private final String wompiUrl;

    /**
     * @param pedidoRepository repositorio de pedidos
     * @param eventoWompiRepository repositorio de eventos Wompi procesados
     * @param reservaStockService servicio de reservas de stock
     * @param emailService servicio de email para notificaciones
     * @param publicKey      llave pública de Wompi (WOMPI_PUBLIC_KEY)
     * @param integritySecret secreto de integridad de Wompi (WOMPI_INTEGRITY_SECRET)
     * @param privateKey     llave privada de Wompi (WOMPI_PRIVATE_KEY)
     * @param eventsKey      secreto de eventos de Wompi (WOMPI_EVENTS_KEY) para verificar webhooks
     * @param wompiUrl       URL base del API de Wompi (WOMPI_URL)
     * @author demonicp
     */
    public WompiService(PedidoRepository pedidoRepository,
                        EventoWompiRepository eventoWompiRepository,
                        ReservaStockService reservaStockService,
                        ReservaInsumoService reservaInsumoService,
                        EmailService emailService,
                        PagoPedidoRepository pagoPedidoRepository,
                        @Value("${WOMPI_PUBLIC_KEY:}") String publicKey,
                        @Value("${WOMPI_INTEGRITY_SECRET:}") String integritySecret,
                        @Value("${WOMPI_PRIVATE_KEY:}") String privateKey,
                        @Value("${WOMPI_EVENTS_KEY:}") String eventsKey,
                        @Value("${WOMPI_URL:https://sandbox.wompi.co/v1}") String wompiUrl) {
        this.pedidoRepository = pedidoRepository;
        this.eventoWompiRepository = eventoWompiRepository;
        this.reservaStockService = reservaStockService;
        this.reservaInsumoService = reservaInsumoService;
        this.emailService = emailService;
        this.pagoPedidoRepository = pagoPedidoRepository;
        this.publicKey = publicKey;
        this.integritySecret = integritySecret;
        this.privateKey = privateKey;
        this.eventsKey = eventsKey;
        this.wompiUrl = wompiUrl;
    }

    @PostConstruct
    public void debugWompiEnv() {
        log.info("WOMPI_PUBLIC_KEY loaded: {}", publicKey != null && !publicKey.isBlank());
        log.info("WOMPI_INTEGRITY_SECRET loaded: {}", integritySecret != null && !integritySecret.isBlank());
        log.info("WOMPI_PRIVATE_KEY loaded: {}", privateKey != null && !privateKey.isBlank());
        log.info("WOMPI_EVENTS_KEY loaded: {}", eventsKey != null && !eventsKey.isBlank());
    }

    /**
     * Verifica si las credenciales de Wompi están configuradas.
     * Si no lo están, el sistema opera en modo simulación.
     * @return true si hay credenciales configuradas
     * @author demonicp
     */
    public boolean hayCredencialesWompi() {
        return publicKey != null && !publicKey.isBlank()
            && integritySecret != null && !integritySecret.isBlank();
    }

    /**
     * Genera una referencia única para la transacción.
     * @param pedidoId ID del pedido
     * @param tipoPago tipo de pago (PRIMER_PAGO, SEGUNDO_PAGO)
     * @return referencia única
     * @author demonicp
     */
    private String generarReferencia(Long pedidoId, String tipoPago) {
        return "PED-" + pedidoId + "-" + tipoPago + "-" + System.currentTimeMillis();
    }

    /**
     * Genera la firma de integridad SHA256 requerida por Wompi.
     * Fórmula: SHA256(reference + amountInCents + currency + integritySecret)
     * @param reference referencia única de pago
     * @param amountInCents monto en centavos
     * @return hash hexadecimal SHA256
     * @author demonicp
     */
    private String generarFirma(String reference, Long amountInCents) {
        try {
            String raw = reference + amountInCents + CURRENCY + integritySecret;
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(raw.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (byte b : hash) {
                hex.append(String.format("%02x", b));
            }
            return hex.toString();
        } catch (Exception e) {
            throw new RuntimeException("Error al generar firma Wompi", e);
        }
    }

    /**
     * Calcula el monto del pedido en centavos según el tipo de pago.
     * PRIMER_PAGO calcula 50%; si pagoCompleto es true, calcula el 100%.
     * SEGUNDO_PAGO siempre calcula el 50% restante.
     * @param pedido pedido a calcular
     * @param tipoPago tipo de pago (PRIMER_PAGO, SEGUNDO_PAGO)
     * @param pagoCompleto si es true, cobra el 100% en lugar del 50%
     * @return monto en centavos (long)
     * @author demonicp
     */
    private Long calcularMontoEnCentavos(Pedido pedido, String tipoPago, boolean pagoCompleto) {
        BigDecimal total = pedido.getTotalPedido() != null ? pedido.getTotalPedido() : BigDecimal.ZERO;
        BigDecimal monto;
        if ("SEGUNDO_PAGO".equals(tipoPago)) {
            monto = total.multiply(BigDecimal.valueOf(0.5)).setScale(0, RoundingMode.HALF_UP);
        } else if (pagoCompleto) {
            monto = total;
        } else {
            monto = total.multiply(BigDecimal.valueOf(0.5)).setScale(0, RoundingMode.HALF_UP);
        }
        return monto.multiply(BigDecimal.valueOf(100)).longValue();
    }

    /**
     * Inicia un pago generando la referencia y firma para Wompi Web Checkout.
     * En modo simulación (sin credenciales) retorna signature=null.
     * @param pedidoId   ID del pedido
     * @param tipoPago   tipo de pago (PRIMER_PAGO, SEGUNDO_PAGO)
     * @param responseUrl URL a la que Wompi redirigirá después del pago
     * @param pagoCompleto si es true, cobra el 100% en lugar del 50%
     * @return respuesta con datos para el formulario de Wompi
     * @author demonicp
     */
    @Transactional
    public WompiIniciarResponse iniciarPago(Long pedidoId, String tipoPago, String responseUrl, boolean pagoCompleto) {
        Pedido pedido = pedidoRepository.findByIdForUpdate(pedidoId)
                .orElseThrow(() -> new EntityNotFoundException("Pedido no encontrado: " + pedidoId));

        if (pedido.getEstado() == Estado.CANCELADO) {
            throw new ValidacionException("No se puede iniciar el pago de un pedido cancelado.");
        }
        BigDecimal total = pedido.getTotalPedido() != null ? pedido.getTotalPedido() : BigDecimal.ZERO;
        BigDecimal pagado = pedido.getMontoPagado() != null ? pedido.getMontoPagado() : BigDecimal.ZERO;
        if (total.signum() > 0 && pagado.compareTo(total) >= 0) {
            throw new ValidacionException("El pedido ya fue pagado completamente.");
        }

        String reference = generarReferencia(pedidoId, tipoPago);
        Long amountInCents = calcularMontoEnCentavos(pedido, tipoPago, pagoCompleto);

        pedido.setReferenciaTransaccion(reference);
        pedido.setEstadoTransaccion("PENDIENTE");
        pedido.setMontoEsperadoCentavos(amountInCents);
        pedidoRepository.save(pedido);

        WompiIniciarResponse response = new WompiIniciarResponse();
        response.setPedidoId(pedidoId);
        response.setReference(reference);
        response.setCurrency(CURRENCY);
        response.setAmountInCents(amountInCents);
        response.setRedirectUrl(agregarParametro(responseUrl, "pedidoId", String.valueOf(pedidoId)));

        if (hayCredencialesWompi()) {
            response.setPublicKey(publicKey);
            response.setSignature(generarFirma(reference, amountInCents));
        } else {
            response.setPublicKey(null);
            response.setSignature(null);
        }

        return response;
    }

    /**
     * Consulta el estado real del pago de un pedido.
     * @param pedidoId ID del pedido
     * @return estado de pago sin datos sensibles del cliente
     * @author santiago
     */
    @Transactional(readOnly = true)
    public EstadoPagoDTO obtenerEstadoPago(Long pedidoId) {
        Pedido pedido = pedidoRepository.findById(pedidoId)
                .orElseThrow(() -> new EntityNotFoundException("Pedido no encontrado: " + pedidoId));
        return toEstadoPagoDTO(pedido);
    }

    /**
     * Consulta el estado real del pago de un pedido por token público.
     * @param token token de pago del pedido
     * @return estado de pago sin datos sensibles del cliente
     * @author santiago
     */
    @Transactional(readOnly = true)
    public EstadoPagoDTO obtenerEstadoPagoPorToken(String token) {
        Pedido pedido = pedidoRepository.findByPagoToken(token)
                .orElseThrow(() -> new EntityNotFoundException("Pedido no encontrado para el token"));
        return toEstadoPagoDTO(pedido);
    }

    private EstadoPagoDTO toEstadoPagoDTO(Pedido pedido) {
        EstadoPagoDTO dto = new EstadoPagoDTO();
        dto.setPedidoId(pedido.getId());
        dto.setEstado(pedido.getEstado() != null ? pedido.getEstado().name() : null);
        dto.setEstadoTransaccion(pedido.getEstadoTransaccion());
        BigDecimal total = pedido.getTotalPedido() != null ? pedido.getTotalPedido() : BigDecimal.ZERO;
        BigDecimal pagado = pedido.getMontoPagado() != null ? pedido.getMontoPagado() : BigDecimal.ZERO;
        dto.setTotal(total);
        dto.setMontoPagado(pagado);
        dto.setMontoPendiente(total.subtract(pagado).max(BigDecimal.ZERO));
        dto.setRequiereRevision(Boolean.TRUE.equals(pedido.getRequiereRevision()));
        dto.setNotaRevision(pedido.getNotaRevision());
        return dto;
    }

    /**
     * Verifica la firma del webhook de Wompi según su documentación oficial.
     * Fórmula: SHA256(valores de signature.properties concatenados en orden
     * + campo timestamp del evento + secreto de eventos WOMPI_EVENTS_KEY).
     * @param payload JSON parseado del webhook
     * @return true si la firma es válida
     * @author demonicp
     */
    public boolean validarFirmaWebhook(Map<String, Object> payload) {
        try {
            if (payload == null) {
                return false;
            }
            if (eventsKey == null || eventsKey.isBlank()) {
                log.warn("WOMPI_EVENTS_KEY no configurada — no se puede verificar firma del webhook");
                return false;
            }

            Map<String, Object> signature = (Map<String, Object>) payload.get("signature");
            if (signature == null) {
                log.warn("Webhook sin campo signature");
                return false;
            }

            String checksum = (String) signature.get("checksum");
            List<String> properties = (List<String>) signature.get("properties");

            if (checksum == null || properties == null || properties.isEmpty()) {
                log.warn("Webhook con signature incompleto: checksum={}, properties={}", checksum, properties);
                return false;
            }

            StringBuilder concatenado = new StringBuilder();
            for (String prop : properties) {
                Object valor = extraerPropiedad(payload, prop);
                if (valor == null) {
                    log.warn("No se pudo extraer propiedad: {}", prop);
                    return false;
                }
                concatenado.append(valor);
            }

            Object timestamp = payload.get("timestamp");
            if (timestamp == null) {
                log.warn("Webhook sin campo timestamp");
                return false;
            }
            concatenado.append(timestamp);
            concatenado.append(eventsKey);

            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(concatenado.toString().getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (byte b : hash) {
                hex.append(String.format("%02x", b));
            }
            String calculated = hex.toString();
            boolean valida = calculated.equalsIgnoreCase(checksum);
            if (!valida) {
                log.warn("Firma webhook invalida. Esperada: {}, Calculada: {}", checksum, calculated);
            }
            return valida;
        } catch (Exception e) {
            log.error("Error verificando firma webhook", e);
            return false;
        }
    }

    /**
     * Extrae el valor de una propiedad con formato "transaction.id" del payload.
     * Busca primero en payload.data.transaction.id, luego en payload.transaction.id.
     * @param payload JSON parseado
     * @param property ruta de la propiedad (ej: "transaction.status")
     * @return valor encontrado o null
     * @author demonicp
     */
    private Object extraerPropiedad(Map<String, Object> payload, String property) {
        String[] partes = property.split("\\.");
        Object actual = payload;

        if (actual instanceof Map<?, ?> map && map.containsKey("data")) {
            actual = map.get("data");
        }

        for (String parte : partes) {
            if (actual instanceof Map<?, ?> map) {
                actual = map.get(parte);
                if (actual == null) return null;
            } else {
                return null;
            }
        }
        return actual;
    }

    /**
     * Procesa el webhook enviado por Wompi cuando una transacción cambia de estado.
     * Valida monto, moneda, referencia y estado; registra el evento para idempotencia
     * y consume o libera las reservas de stock según corresponda.
     * @param transaction objeto con datos de la transacción según el webhook de Wompi
     * @return true si el evento fue aceptado (procesado o duplicado), false si fue rechazado
     * @author demonicp
     */
    @Transactional
    public boolean procesarWebhook(WompiTransaction transaction) {
        if (transaction == null
                || transaction.getReference() == null || transaction.getReference().isBlank()
                || transaction.getId() == null || transaction.getId().isBlank()
                || transaction.getStatus() == null || transaction.getStatus().isBlank()) {
            log.warn("Webhook Wompi con datos incompletos");
            return false;
        }

        String reference = transaction.getReference();
        Optional<Pedido> optPedido = pedidoRepository.findByReferenciaTransaccionForUpdate(reference);

        if (optPedido.isEmpty()) {
            log.warn("Webhook Wompi para referencia desconocida: {}", reference);
            return false;
        }

        Pedido pedido = optPedido.get();
        String transactionId = transaction.getId();
        String status = transaction.getStatus().toUpperCase(Locale.ROOT);
        String eventId = transaction.getEventId();
        if (eventId == null || eventId.isBlank()) {
            eventId = "tx:" + transactionId + ":" + status;
        }
        if (eventId.length() > 128) {
            eventId = eventId.substring(0, 128);
        }

        if (eventoWompiRepository.existsByEventId(eventId)
                || eventoWompiRepository.existsByTransactionIdAndEstado(transactionId, status)) {
            log.info("Evento Wompi duplicado ignorado: eventId={}, tx={}, status={}", eventId, transactionId, status);
            return true;
        }

        if (!ESTADOS_WOMPI_VALIDOS.contains(status)) {
            log.warn("Estado Wompi no reconocido: {} para pedido {}", status, pedido.getId());
            return false;
        }

        if (transaction.getCurrency() == null || !CURRENCY.equalsIgnoreCase(transaction.getCurrency())) {
            log.warn("Moneda Wompi inválida para pedido {}: {}", pedido.getId(), transaction.getCurrency());
            return false;
        }

        Long amountInCents = transaction.getAmountInCents();
        if (amountInCents == null || amountInCents <= 0) {
            log.warn("Monto Wompi inválido para pedido {}: {}", pedido.getId(), amountInCents);
            return false;
        }

        if (pedido.getMontoEsperadoCentavos() != null && !pedido.getMontoEsperadoCentavos().equals(amountInCents)) {
            log.warn("Monto Wompi no coincide con el esperado para pedido {}: esperado={}, recibido={}",
                    pedido.getId(), pedido.getMontoEsperadoCentavos(), amountInCents);
            return false;
        }

        if ("APPROVED".equals(status)) {
            BigDecimal montoRecibido = BigDecimal.valueOf(amountInCents)
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
            BigDecimal total = pedido.getTotalPedido() != null ? pedido.getTotalPedido() : BigDecimal.ZERO;
            BigDecimal actualPagado = pedido.getMontoPagado() != null ? pedido.getMontoPagado() : BigDecimal.ZERO;
            BigDecimal pendiente = total.subtract(actualPagado).max(BigDecimal.ZERO);
            if (montoRecibido.compareTo(pendiente) > 0) {
                log.warn("Pago Wompi excede el saldo pendiente del pedido {}: monto={}, pendiente={}",
                        pedido.getId(), montoRecibido, pendiente);
                return false;
            }

            pedido.setIdTransaccion(transactionId);
            pedido.setEstadoTransaccion(status);
            pedido.setMontoPagado(actualPagado.add(montoRecibido));

            PagoPedido pago = new PagoPedido();
            pago.setPedido(pedido);
            pago.setMonto(montoRecibido);
            pago.setFecha(java.time.LocalDateTime.now());
            pago.setReferencia(reference);
            pago.setEstado(status);
            pagoPedidoRepository.save(pago);

            boolean pagoCompleto = total.signum() > 0 && pedido.getMontoPagado().compareTo(total) >= 0;
            pedido.setEstado(pagoCompleto ? Estado.PENDIENTE_DE_ENTREGA : Estado.EN_PROCESO);
            pedidoRepository.save(pedido);

            if (pagoCompleto) {
                reservaStockService.consumirReservasPedido(pedido.getId());
                reservaInsumoService.consumirReservasPedido(pedido.getId());
            } else {
                reservaStockService.renovarReservasActivasPedido(pedido.getId());
                reservaInsumoService.renovarReservasActivasPedido(pedido.getId());
            }

            enviarEmailPagoRecibido(pedido);
        } else {
            pedido.setIdTransaccion(transactionId);
            pedido.setEstadoTransaccion(status);
            pedidoRepository.save(pedido);

            if ("DECLINED".equals(status) || "VOIDED".equals(status) || "ERROR".equals(status)) {
                String motivo = "Pago rechazado o anulado (" + status + ")";
                reservaStockService.liberarReservasPedido(pedido.getId(), motivo);
                reservaInsumoService.liberarReservasPedido(pedido.getId(), motivo);
            }
        }

        EventoWompi evento = new EventoWompi();
        evento.setEventId(eventId);
        evento.setTransactionId(transactionId);
        evento.setEstado(status);
        evento.setReferencia(reference);
        evento.setMontoCentavos(amountInCents);
        evento.setMoneda(CURRENCY);
        evento.setPedidoId(pedido.getId());
        evento.setProcesadoEn(Instant.now());
        evento.setPayloadResumen("ref=" + reference + ",status=" + status + ",amount=" + amountInCents);
        eventoWompiRepository.save(evento);

        log.info("Pago pedido {} actualizado: {} -> {}", pedido.getId(), transactionId, status);
        return true;
    }

    /**
     * Agrega un parámetro de consulta a una URL de redireccionamiento.
     * @author santiago
     */
    private String agregarParametro(String url, String nombre, String valor) {
        String base = (url == null || url.isBlank()) ? "/pago/resultado" : url;
        String separador = base.contains("?") ? "&" : "?";
        return base + separador + nombre + "=" + valor;
    }

    private void enviarEmailPagoRecibido(Pedido pedido) {
        if (pedido.getEmailCliente() == null || pedido.getEmailCliente().isBlank()) {
            return;
        }
        String asunto = "Pago recibido - Pedido #" + pedido.getId();
        String cuerpo = "<h2>¡Pago recibido!</h2>"
                + "<p>Tu pedido #" + pedido.getId() + " está en proceso.</p>"
                + "<p>Total pagado: $" + pedido.getMontoPagado() + "</p>";
        emailService.enviarEmail(pedido.getEmailCliente(), asunto, cuerpo);
    }

    /**
     * Clase interna que representa la estructura de una transacción recibida en el webhook de Wompi.
     * @author demonicp
     */
    public static class WompiTransaction {
        private String eventId;
        private String id;
        private String reference;
        private String status;
        private Long amountInCents;
        private String currency;
        private String paymentMethodType;

        public String getEventId() { return eventId; }
        public void setEventId(String eventId) { this.eventId = eventId; }
        public String getId() { return id; }
        public void setId(String id) { this.id = id; }
        public String getReference() { return reference; }
        public void setReference(String reference) { this.reference = reference; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        public Long getAmountInCents() { return amountInCents; }
        public void setAmountInCents(Long amountInCents) { this.amountInCents = amountInCents; }
        public String getCurrency() { return currency; }
        public void setCurrency(String currency) { this.currency = currency; }
        public String getPaymentMethodType() { return paymentMethodType; }
        public void setPaymentMethodType(String paymentMethodType) { this.paymentMethodType = paymentMethodType; }
    }
}
