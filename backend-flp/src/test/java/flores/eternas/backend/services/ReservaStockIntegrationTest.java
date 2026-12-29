package flores.eternas.backend.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import flores.eternas.backend.dto.CatalogoResponse;
import flores.eternas.backend.dto.PedidoRequestDTO;
import flores.eternas.backend.dto.RamoRequestDTO;
import flores.eternas.backend.dto.RamoResponseDTO;
import flores.eternas.backend.dto.WompiIniciarResponse;
import flores.eternas.backend.exception.StockInsuficienteException;
import flores.eternas.backend.exception.ValidacionException;
import flores.eternas.backend.model.CategoriaRamo;
import flores.eternas.backend.model.Pedido;
import flores.eternas.backend.model.Ramo;
import flores.eternas.backend.model.ReservaStock;
import flores.eternas.backend.model.enums.Estado;
import flores.eternas.backend.model.enums.EstadoReserva;
import flores.eternas.backend.repository.CategoriaRamoRepository;
import flores.eternas.backend.repository.EventoWompiRepository;
import flores.eternas.backend.repository.PedidoRepository;
import flores.eternas.backend.repository.RamoRepository;
import flores.eternas.backend.repository.ReservaStockRepository;
import flores.eternas.backend.services.WompiService.WompiTransaction;

/**
 * Pruebas de integracion del control de stock por reservas transaccionales,
 * webhook Wompi idempotente, expiracion, pagos tardios y administracion de stock.
 * @author santiago
 */
@SpringBootTest
@ActiveProfiles("test")
class ReservaStockIntegrationTest {

    @Autowired
    private PedidoService pedidoService;

    @Autowired
    private RamoService ramoService;

    @Autowired
    private WompiService wompiService;

    @Autowired
    private ReservaStockService reservaStockService;

    @Autowired
    private CategoriaRamoRepository categoriaRamoRepository;

    @Autowired
    private RamoRepository ramoRepository;

    @Autowired
    private PedidoRepository pedidoRepository;

    @Autowired
    private ReservaStockRepository reservaStockRepository;

    @Autowired
    private EventoWompiRepository eventoWompiRepository;

    private CategoriaRamo categoria;
    private int secuencia;

    @BeforeEach
    void setUp() {
        secuencia = (int) (System.nanoTime() % 1_000_000);
        categoria = new CategoriaRamo();
        categoria.setDescripcionCategoriaRamo("TestStock-" + secuencia);
        categoria = categoriaRamoRepository.save(categoria);
    }

    private Ramo crearRamo(int stock, BigDecimal precio, String nombre) {
        Ramo ramo = new Ramo();
        ramo.setNombreRamo(nombre + "-" + secuencia + "-" + System.nanoTime());
        ramo.setDescripcionRamo("Ramo de prueba de stock");
        ramo.setPrecioRamo(precio);
        ramo.setStock(stock);
        ramo.setDisponible(true);
        ramo.setCategoriaRamo(categoria);
        return ramoRepository.save(ramo);
    }

    private PedidoRequestDTO requestPedido(Long ramoId, int cantidad) {
        PedidoRequestDTO request = new PedidoRequestDTO();
        request.setNombreCliente("Cliente Prueba");
        request.setEmailCliente(null);
        request.setDireccionEntrega("Calle 1 #2-3");
        request.setFechaEntrega(LocalDate.now().plusDays(1));
        request.setTipoPedido("CATALOGO");
        request.setTipoPago("COMPLETO");
        request.setCiudad("Palmira");
        request.setRegion("Valle del Cauca");

        PedidoRequestDTO.ItemPedidoDTO item = new PedidoRequestDTO.ItemPedidoDTO();
        item.setIdRamo(ramoId);
        item.setCantidad(cantidad);
        request.setItems(List.of(item));
        return request;
    }

    private Pedido crearPedido(Ramo ramo, int cantidad) {
        return pedidoService.crearPedidoPendiente(requestPedido(ramo.getId(), cantidad));
    }

    private ReservaStock reservaDe(Pedido pedido, Ramo ramo) {
        return reservaStockRepository.findByPedidoIdAndRamoId(pedido.getId(), ramo.getId())
                .orElseThrow(() -> new AssertionError("No se encontro la reserva del pedido y ramo"));
    }

    private WompiTransaction transaccion(String eventId, String txId, String reference, String status,
                                         Long amountInCents, String currency) {
        WompiTransaction tx = new WompiTransaction();
        tx.setEventId(eventId);
        tx.setId(txId);
        tx.setReference(reference);
        tx.setStatus(status);
        tx.setAmountInCents(amountInCents);
        tx.setCurrency(currency);
        return tx;
    }

    private RamoRequestDTO ramoDto(Ramo ramo, Integer stock) {
        RamoRequestDTO dto = new RamoRequestDTO();
        dto.setNombreRamo(ramo.getNombreRamo());
        dto.setPrecioRamo(ramo.getPrecioRamo());
        dto.setDescripcionRamo(ramo.getDescripcionRamo());
        dto.setIdCategoriaRamo(categoria.getId());
        dto.setDisponible(true);
        dto.setStock(stock);
        dto.setDetallesRamo(new ArrayList<>());
        return dto;
    }

    private boolean catalogoContiene(CatalogoResponse catalogo, Long ramoId) {
        if (catalogo.getPredefinidos() != null
                && catalogo.getPredefinidos().stream().anyMatch(r -> r.getId().equals(ramoId))) {
            return true;
        }
        if (catalogo.getTemporada() != null
                && catalogo.getTemporada().stream().anyMatch(r -> r.getId().equals(ramoId))) {
            return true;
        }
        return catalogo.getSecciones() != null && catalogo.getSecciones().stream()
                .filter(s -> s.getRamos() != null)
                .flatMap(s -> s.getRamos().stream())
                .anyMatch(r -> r.getId().equals(ramoId));
    }

    @Test
    void testReservaAtomicaNoPermiteSobreventaYDevuelveDetalle() {
        Ramo ramo = crearRamo(3, new BigDecimal("100.00"), "Ramo Sobreventa");

        Pedido primero = crearPedido(ramo, 2);
        assertEquals(2L, reservaStockService.reservadoActivo(ramo.getId(), Instant.now()));
        RamoResponseDTO vistaAdmin = ramoService.obtenerPorId(ramo.getId());
        assertEquals(2, vistaAdmin.getStockReservado());
        assertEquals(1, vistaAdmin.getStockVendible());

        long pedidosAntes = pedidoRepository.count();
        StockInsuficienteException ex = assertThrows(StockInsuficienteException.class,
                () -> pedidoService.crearPedidoPendiente(requestPedido(ramo.getId(), 2)));

        assertEquals(1, ex.getDetalles().size());
        assertEquals(ramo.getId(), ex.getDetalles().get(0).getRamoId());
        assertEquals(2, ex.getDetalles().get(0).getSolicitado().intValue());
        assertEquals(1, ex.getDetalles().get(0).getDisponible().intValue());
        assertEquals(pedidosAntes, pedidoRepository.count());
        assertEquals(2L, reservaStockService.reservadoActivo(ramo.getId(), Instant.now()));

        reservaStockService.reservarParaPedido(primero.getId(), Map.of(ramo.getId(), 2));
        List<ReservaStock> reservas = reservaStockRepository.findByPedidoIdOrderByRamoIdAsc(primero.getId());
        assertEquals(1, reservas.size());
        assertEquals(2, reservas.get(0).getCantidad());
        assertEquals(EstadoReserva.ACTIVA, reservas.get(0).getEstado());
    }

    @Test
    void testPagoCompletoConsumeStockUnaSolaVezYWebhookEsIdempotente() {
        Ramo ramo = crearRamo(5, new BigDecimal("100.00"), "Ramo Pago Completo");
        Pedido pedido = crearPedido(ramo, 2);

        WompiIniciarResponse inicio = wompiService.iniciarPago(
                pedido.getId(), "PRIMER_PAGO", "http://localhost/pago/resultado", true);
        assertEquals(20000L, inicio.getAmountInCents());
        assertTrue(inicio.getRedirectUrl().contains("pedidoId=" + pedido.getId()));

        Pedido conReferencia = pedidoRepository.findById(pedido.getId()).orElseThrow();
        assertEquals("PENDIENTE", conReferencia.getEstadoTransaccion());
        assertEquals(20000L, conReferencia.getMontoEsperadoCentavos());

        WompiTransaction tx = transaccion("evt-pago-completo-1", "tx-pago-completo-1",
                inicio.getReference(), "APPROVED", 20000L, "COP");
        assertTrue(wompiService.procesarWebhook(tx));

        Pedido pagado = pedidoRepository.findById(pedido.getId()).orElseThrow();
        assertEquals(Estado.PENDIENTE_DE_ENTREGA, pagado.getEstado());
        assertEquals(0, pagado.getMontoPagado().compareTo(new BigDecimal("200.00")));
        assertEquals(3, ramoRepository.findById(ramo.getId()).orElseThrow().getStock());
        ReservaStock reserva = reservaDe(pedido, ramo);
        assertEquals(EstadoReserva.CONSUMIDA, reserva.getEstado());
        assertTrue(eventoWompiRepository.existsByEventId("evt-pago-completo-1"));

        assertTrue(wompiService.procesarWebhook(tx));
        WompiTransaction mismoPagoNuevoEvento = transaccion("evt-pago-completo-2", "tx-pago-completo-1",
                inicio.getReference(), "APPROVED", 20000L, "COP");
        assertTrue(wompiService.procesarWebhook(mismoPagoNuevoEvento));

        Pedido trasDuplicados = pedidoRepository.findById(pedido.getId()).orElseThrow();
        assertEquals(0, trasDuplicados.getMontoPagado().compareTo(new BigDecimal("200.00")));
        assertEquals(3, ramoRepository.findById(ramo.getId()).orElseThrow().getStock());
        assertEquals(EstadoReserva.CONSUMIDA, reservaDe(pedido, ramo).getEstado());
        assertFalse(eventoWompiRepository.existsByEventId("evt-pago-completo-2"));
    }

    @Test
    void testWebhookRechazaMontoMonedaYEstadoInvalidosSinCambiarReserva() {
        Ramo ramo = crearRamo(5, new BigDecimal("100.00"), "Ramo Webhook Invalido");
        Pedido pedido = crearPedido(ramo, 2);
        WompiIniciarResponse inicio = wompiService.iniciarPago(
                pedido.getId(), "PRIMER_PAGO", "http://localhost/pago/resultado", true);

        assertFalse(wompiService.procesarWebhook(transaccion("evt-monto-malo", "tx-monto-malo",
                inicio.getReference(), "APPROVED", 10000L, "COP")));
        assertFalse(wompiService.procesarWebhook(transaccion("evt-moneda-mala", "tx-moneda-mala",
                inicio.getReference(), "APPROVED", 20000L, "USD")));
        assertFalse(wompiService.procesarWebhook(transaccion("evt-estado-malo", "tx-estado-malo",
                inicio.getReference(), "DESCONOCIDO", 20000L, "COP")));

        Pedido sinCambios = pedidoRepository.findById(pedido.getId()).orElseThrow();
        assertEquals(Estado.EN_PROCESO, sinCambios.getEstado());
        assertEquals(0, sinCambios.getMontoPagado().compareTo(BigDecimal.ZERO));
        assertEquals(5, ramoRepository.findById(ramo.getId()).orElseThrow().getStock());
        assertEquals(EstadoReserva.ACTIVA, reservaDe(pedido, ramo).getEstado());
        assertEquals(2L, reservaStockService.reservadoActivo(ramo.getId(), Instant.now()));
    }

    @Test
    void testWebhookDeclinadoLiberaReservaSinDescontarStock() {
        Ramo ramo = crearRamo(5, new BigDecimal("100.00"), "Ramo Declinado");
        Pedido pedido = crearPedido(ramo, 2);
        WompiIniciarResponse inicio = wompiService.iniciarPago(
                pedido.getId(), "PRIMER_PAGO", "http://localhost/pago/resultado", true);

        assertTrue(wompiService.procesarWebhook(transaccion("evt-declinado", "tx-declinado",
                inicio.getReference(), "DECLINED", 20000L, "COP")));

        Pedido actualizado = pedidoRepository.findById(pedido.getId()).orElseThrow();
        assertEquals(Estado.EN_PROCESO, actualizado.getEstado());
        assertEquals("DECLINED", actualizado.getEstadoTransaccion());
        assertEquals(0, actualizado.getMontoPagado().compareTo(BigDecimal.ZERO));
        assertEquals(5, ramoRepository.findById(ramo.getId()).orElseThrow().getStock());
        assertEquals(EstadoReserva.LIBERADA, reservaDe(pedido, ramo).getEstado());
        assertEquals(0L, reservaStockService.reservadoActivo(ramo.getId(), Instant.now()));
        assertTrue(ramoService.obtenerPorId(ramo.getId()).isDisponibleEfectivo());
    }

    @Test
    void testPagoParcialRenuevaReservaYSegundoPagoCompletoConsume() {
        Ramo ramo = crearRamo(5, new BigDecimal("100.00"), "Ramo Pago Parcial");
        Pedido pedido = crearPedido(ramo, 2);

        WompiIniciarResponse primerPago = wompiService.iniciarPago(
                pedido.getId(), "PRIMER_PAGO", "http://localhost/pago/resultado", false);
        assertEquals(10000L, primerPago.getAmountInCents());
        assertTrue(wompiService.procesarWebhook(transaccion("evt-parcial-1", "tx-parcial-1",
                primerPago.getReference(), "APPROVED", 10000L, "COP")));

        Pedido trasPrimerPago = pedidoRepository.findById(pedido.getId()).orElseThrow();
        assertEquals(Estado.EN_PROCESO, trasPrimerPago.getEstado());
        assertEquals(0, trasPrimerPago.getMontoPagado().compareTo(new BigDecimal("100.00")));
        assertEquals(5, ramoRepository.findById(ramo.getId()).orElseThrow().getStock());
        ReservaStock reservaActiva = reservaDe(pedido, ramo);
        assertEquals(EstadoReserva.ACTIVA, reservaActiva.getEstado());
        assertTrue(reservaActiva.getFechaExpiracion().isAfter(Instant.now()));

        WompiIniciarResponse segundoPago = wompiService.iniciarPago(
                pedido.getId(), "SEGUNDO_PAGO", "http://localhost/pago/resultado", false);
        assertEquals(10000L, segundoPago.getAmountInCents());
        assertTrue(wompiService.procesarWebhook(transaccion("evt-parcial-2", "tx-parcial-2",
                segundoPago.getReference(), "APPROVED", 10000L, "COP")));

        Pedido pagado = pedidoRepository.findById(pedido.getId()).orElseThrow();
        assertEquals(Estado.PENDIENTE_DE_ENTREGA, pagado.getEstado());
        assertEquals(0, pagado.getMontoPagado().compareTo(new BigDecimal("200.00")));
        assertEquals(3, ramoRepository.findById(ramo.getId()).orElseThrow().getStock());
        assertEquals(EstadoReserva.CONSUMIDA, reservaDe(pedido, ramo).getEstado());
    }

    @Test
    void testJobExpiraReservasVencidasYLiberaStockVendible() {
        Ramo ramo = crearRamo(2, new BigDecimal("100.00"), "Ramo Expiracion");
        Pedido pedido = crearPedido(ramo, 2);

        ReservaStock reserva = reservaDe(pedido, ramo);
        reserva.setFechaExpiracion(Instant.now().minusSeconds(60));
        reservaStockRepository.saveAndFlush(reserva);

        int expiradas = reservaStockService.expirarReservasVencidas();
        assertTrue(expiradas >= 1);
        assertEquals(EstadoReserva.EXPIRADA, reservaDe(pedido, ramo).getEstado());
        assertEquals(2, ramoRepository.findById(ramo.getId()).orElseThrow().getStock());
        RamoResponseDTO dto = ramoService.obtenerPorId(ramo.getId());
        assertEquals(0, dto.getStockReservado());
        assertEquals(2, dto.getStockVendible());
        assertTrue(dto.isDisponibleEfectivo());
    }

    @Test
    void testPagoTardioSinStockMarcaPedidoParaRevision() {
        Ramo ramo = crearRamo(2, new BigDecimal("100.00"), "Ramo Pago Tardio");
        Pedido pedidoTardio = crearPedido(ramo, 2);

        ReservaStock reservaTardia = reservaDe(pedidoTardio, ramo);
        reservaTardia.setFechaExpiracion(Instant.now().minusSeconds(60));
        reservaStockRepository.saveAndFlush(reservaTardia);
        reservaStockService.expirarReservasVencidas();

        Pedido pedidoOportuno = crearPedido(ramo, 2);
        WompiIniciarResponse pagoOportuno = wompiService.iniciarPago(
                pedidoOportuno.getId(), "PRIMER_PAGO", "http://localhost/pago/resultado", true);
        assertTrue(wompiService.procesarWebhook(transaccion("evt-oportuno", "tx-oportuno",
                pagoOportuno.getReference(), "APPROVED", 20000L, "COP")));
        assertEquals(0, ramoRepository.findById(ramo.getId()).orElseThrow().getStock());

        WompiIniciarResponse pagoTardio = wompiService.iniciarPago(
                pedidoTardio.getId(), "PRIMER_PAGO", "http://localhost/pago/resultado", true);
        assertTrue(wompiService.procesarWebhook(transaccion("evt-tardio", "tx-tardio",
                pagoTardio.getReference(), "APPROVED", 20000L, "COP")));

        Pedido conRevision = pedidoRepository.findById(pedidoTardio.getId()).orElseThrow();
        assertEquals(Estado.PENDIENTE_DE_ENTREGA, conRevision.getEstado());
        assertEquals(0, conRevision.getMontoPagado().compareTo(new BigDecimal("200.00")));
        assertTrue(conRevision.getRequiereRevision());
        assertNotNull(conRevision.getNotaRevision());
        assertTrue(conRevision.getNotaRevision().contains("Pago aprobado sin stock disponible"));
        assertEquals(0, ramoRepository.findById(ramo.getId()).orElseThrow().getStock());
        assertEquals(0, ramoService.obtenerPorId(ramo.getId()).getStockVendible());
        assertFalse(ramoService.obtenerPorId(ramo.getId()).isDisponibleEfectivo());
    }

    @Test
    void testCatalogoOcultaRamoAgotadoPorReservaYReapareceAlCancelar() {
        Ramo ramo = crearRamo(1, new BigDecimal("100.00"), "Ramo Catalogo Stock");
        Pedido pedido = crearPedido(ramo, 1);

        assertFalse(catalogoContiene(ramoService.obtenerCatalogo(), ramo.getId()));
        assertFalse(ramoService.obtenerDetalle(ramo.getId()).isDisponibleEfectivo());
        assertEquals(0, ramoService.obtenerDetalle(ramo.getId()).getStockVendible());

        pedidoService.actualizarEstadoPedido(pedido.getId(), "CANCELADO");

        assertTrue(catalogoContiene(ramoService.obtenerCatalogo(), ramo.getId()));
        assertTrue(ramoService.obtenerDetalle(ramo.getId()).isDisponibleEfectivo());
        assertEquals(1, ramoService.obtenerDetalle(ramo.getId()).getStockVendible());
        assertEquals(EstadoReserva.LIBERADA, reservaDe(pedido, ramo).getEstado());
    }

    @Test
    void testAdminNoPuedeDejarStockMenorAlReservadoActivo() {
        Ramo ramo = crearRamo(5, new BigDecimal("100.00"), "Ramo Admin Stock");
        Pedido pedido = crearPedido(ramo, 3);

        ValidacionException ex = assertThrows(ValidacionException.class,
                () -> ramoService.actualizar(ramo.getId(), ramoDto(ramo, 2)));
        assertTrue(ex.getMessage().contains("reservadas activas (3)"));
        assertTrue(ex.getMessage().contains("Stock total: 2, reservado: 3, vendible: 0"));
        assertEquals(5, ramoRepository.findById(ramo.getId()).orElseThrow().getStock());
        assertEquals(EstadoReserva.ACTIVA, reservaDe(pedido, ramo).getEstado());

        ValidacionException negativa = assertThrows(ValidacionException.class,
                () -> ramoService.actualizar(ramo.getId(), ramoDto(ramo, -1)));
        assertTrue(negativa.getMessage().contains("no puede ser negativo"));

        RamoResponseDTO actualizado = ramoService.actualizar(ramo.getId(), ramoDto(ramo, 4));
        assertEquals(4, actualizado.getStock());
        assertEquals(3, actualizado.getStockReservado());
        assertEquals(1, actualizado.getStockVendible());
        assertTrue(actualizado.isDisponibleEfectivo());
    }
}
