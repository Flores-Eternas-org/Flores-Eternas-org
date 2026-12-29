package flores.eternas.backend.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import flores.eternas.backend.dto.ConsumoEstandarDTO;
import flores.eternas.backend.dto.CrearPedidoRequest;
import flores.eternas.backend.dto.InventarioDTO;
import flores.eternas.backend.dto.PedidoRequestDTO;
import flores.eternas.backend.dto.WompiIniciarResponse;
import flores.eternas.backend.exception.StockInsuficienteException;
import flores.eternas.backend.exception.ValidacionException;
import flores.eternas.backend.model.DetalleRamo;
import flores.eternas.backend.model.Inventario;
import flores.eternas.backend.model.Pedido;
import flores.eternas.backend.model.Ramo;
import flores.eternas.backend.model.ReservaInsumo;
import flores.eternas.backend.model.ReservaStock;
import flores.eternas.backend.model.TipoFlor;
import flores.eternas.backend.model.enums.Estado;
import flores.eternas.backend.model.enums.EstadoReserva;
import flores.eternas.backend.model.enums.UnidadMedida;
import flores.eternas.backend.repository.InventarioRepository;
import flores.eternas.backend.repository.PedidoRepository;
import flores.eternas.backend.repository.RamoRepository;
import flores.eternas.backend.repository.ReservaInsumoRepository;
import flores.eternas.backend.repository.ReservaStockRepository;
import flores.eternas.backend.repository.TipoFlorRepository;
import flores.eternas.backend.services.WompiService.WompiTransaction;

/**
 * Pruebas de integracion de reservas de insumos con recetas, pedidos y pagos Wompi.
 * @author santiago
 */
@SpringBootTest
@ActiveProfiles("test")
class ReservaInsumoIntegrationTest {

    @Autowired
    private PedidoService pedidoService;

    @Autowired
    private WompiService wompiService;

    @Autowired
    private InventarioService inventarioService;

    @Autowired
    private ConsumoEstandarService consumoService;

    @Autowired
    private ReservaInsumoService reservaInsumoService;

    @Autowired
    private ReservaStockService reservaStockService;

    @Autowired
    private InventarioRepository inventarioRepository;

    @Autowired
    private TipoFlorRepository tipoFlorRepository;

    @Autowired
    private RamoRepository ramoRepository;

    @Autowired
    private PedidoRepository pedidoRepository;

    @Autowired
    private ReservaInsumoRepository reservaInsumoRepository;

    @Autowired
    private ReservaStockRepository reservaStockRepository;

    private String sufijo;
    private int contador;

    @BeforeEach
    void setUp() {
        sufijo = "-" + System.nanoTime();
        contador = 0;
    }

    @AfterEach
    void limpiarRecetaBase() {
        consumoService.reemplazar("BASE_PERSONALIZADO", null, List.of());
    }

    private String nombre(String base) {
        return base + sufijo + "-" + (++contador);
    }

    private Inventario crearInsumo(String nombre, UnidadMedida unidad, String stock) {
        Inventario insumo = new Inventario();
        insumo.setNombreInventario(nombre(nombre));
        insumo.setDescripcionInventario("Insumo de prueba");
        insumo.setUnidadMedida(unidad);
        insumo.setStock(stock != null ? new BigDecimal(stock) : null);
        insumo.setPrecioCosto(new BigDecimal("1000"));
        insumo.setPrecioVenta(new BigDecimal("2000"));
        insumo.setEstado(Estado.DISPONIBLE);
        return inventarioRepository.save(insumo);
    }

    private TipoFlor crearFlor(String nombre, String precioUnidad) {
        TipoFlor flor = new TipoFlor();
        flor.setDescripcionFlor(nombre(nombre));
        flor.setPrecioUnidad(new BigDecimal(precioUnidad));
        flor.setPorcentajePorMayor(new BigDecimal("0.10"));
        return tipoFlorRepository.save(flor);
    }

    private Ramo crearRamo(String nombre, int stock, String precio, TipoFlor flor, int cantidadFlores) {
        Ramo ramo = new Ramo();
        ramo.setNombreRamo(nombre(nombre));
        ramo.setDescripcionRamo("Ramo de prueba");
        ramo.setPrecioRamo(new BigDecimal(precio));
        ramo.setStock(stock);
        ramo.setDisponible(true);
        ramo = ramoRepository.save(ramo);

        if (flor != null) {
            DetalleRamo detalle = new DetalleRamo();
            detalle.setTipoFlor(flor);
            detalle.setCantidad(cantidadFlores);
            detalle.setRamo(ramo);
            List<DetalleRamo> detalles = new ArrayList<>();
            detalles.add(detalle);
            ramo.setDetallesRamo(detalles);
            ramo = ramoRepository.save(ramo);
        }
        return ramo;
    }

    private ConsumoEstandarDTO.ReglaRequest regla(Inventario insumo, String cantidad) {
        return new ConsumoEstandarDTO.ReglaRequest(insumo.getId(), new BigDecimal(cantidad), null);
    }

    private PedidoRequestDTO requestCatalogo(Long ramoId, int cantidad) {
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

    private CrearPedidoRequest requestPersonalizado(Long florId, int cantidadFlores,
                                                    Long adicionId, int cantidadAdiciones) {
        CrearPedidoRequest request = new CrearPedidoRequest();
        request.setNombreCliente("Cliente Prueba");
        request.setEmailCliente(null);
        request.setDireccionEntrega("Calle 1 #2-3");
        request.setFechaEntrega(LocalDate.now().plusDays(10).toString());
        request.setFlores(List.of(new CrearPedidoRequest.ItemFlorRequest(florId, null, cantidadFlores)));
        if (adicionId != null) {
            request.setAdiciones(List.of(new CrearPedidoRequest.AdicionRequest(adicionId, cantidadAdiciones)));
        }
        return request;
    }

    private WompiTransaction transaccion(String eventId, String txId, String reference, String status,
                                         Long amountInCents) {
        WompiTransaction tx = new WompiTransaction();
        tx.setEventId(eventId);
        tx.setId(txId);
        tx.setReference(reference);
        tx.setStatus(status);
        tx.setAmountInCents(amountInCents);
        tx.setCurrency("COP");
        return tx;
    }

    private ReservaInsumo reservaInsumo(Pedido pedido, Inventario insumo) {
        return reservaInsumoRepository.findByPedidoIdAndInventarioId(pedido.getId(), insumo.getId())
                .orElseThrow(() -> new AssertionError("No se encontro la reserva de insumo"));
    }

    private ReservaStock reservaRamo(Pedido pedido, Ramo ramo) {
        return reservaStockRepository.findByPedidoIdAndRamoId(pedido.getId(), ramo.getId())
                .orElseThrow(() -> new AssertionError("No se encontro la reserva de ramo"));
    }

    private void pagarCompleto(Pedido pedido, String txId) {
        WompiIniciarResponse inicio = wompiService.iniciarPago(
                pedido.getId(), "PRIMER_PAGO", "http://localhost/pago/resultado", true);
        assertTrue(wompiService.procesarWebhook(transaccion(
                "evt-" + txId, txId, inicio.getReference(), "APPROVED", inicio.getAmountInCents())));
    }

    private void expirarReservaInsumo(ReservaInsumo reserva) {
        reserva.setFechaExpiracion(Instant.now().minusSeconds(60));
        reservaInsumoRepository.saveAndFlush(reserva);
    }

    @Test
    void testReservaYConsumoRamoConRecetaFijaYFlor() {
        Inventario cinta = crearInsumo("Cinta", UnidadMedida.METRO, "20");
        Inventario papel = crearInsumo("Papel", UnidadMedida.HOJA, "100");
        TipoFlor flor = crearFlor("Rosa", "3000");
        Ramo ramo = crearRamo("Ramo Receta", 5, "100.00", flor, 10);

        consumoService.reemplazar("FLOR", flor.getId(), List.of(
                regla(cinta, "0.25"),
                regla(papel, "0.50")));
        consumoService.reemplazar("RAMO", ramo.getId(), List.of(regla(cinta, "1.5")));

        Pedido pedido = pedidoService.crearPedidoPendiente(requestCatalogo(ramo.getId(), 2));

        assertEquals(0, new BigDecimal("8").compareTo(reservaInsumo(pedido, cinta).getCantidad()));
        assertEquals(0, new BigDecimal("10").compareTo(reservaInsumo(pedido, papel).getCantidad()));
        InventarioDTO cintaDto = inventarioService.obtenerPorId(cinta.getId());
        assertEquals(0, new BigDecimal("8").compareTo(cintaDto.getStockReservado()));
        assertEquals(0, new BigDecimal("12").compareTo(cintaDto.getStockVendible()));
        assertEquals(0, new BigDecimal("10").compareTo(inventarioService.obtenerPorId(papel.getId()).getStockReservado()));

        WompiIniciarResponse inicio = wompiService.iniciarPago(
                pedido.getId(), "PRIMER_PAGO", "http://localhost/pago/resultado", true);
        WompiTransaction tx = transaccion("evt-consumo-insumos-1", "tx-consumo-insumos-1",
                inicio.getReference(), "APPROVED", inicio.getAmountInCents());
        assertTrue(wompiService.procesarWebhook(tx));

        assertEquals(Estado.PENDIENTE_DE_ENTREGA, pedidoRepository.findById(pedido.getId()).orElseThrow().getEstado());
        assertEquals(0, new BigDecimal("12").compareTo(inventarioRepository.findById(cinta.getId()).orElseThrow().getStock()));
        assertEquals(0, new BigDecimal("90").compareTo(inventarioRepository.findById(papel.getId()).orElseThrow().getStock()));
        assertEquals(EstadoReserva.CONSUMIDA, reservaInsumo(pedido, cinta).getEstado());
        assertEquals(EstadoReserva.CONSUMIDA, reservaInsumo(pedido, papel).getEstado());
        assertEquals(3, ramoRepository.findById(ramo.getId()).orElseThrow().getStock());

        assertTrue(wompiService.procesarWebhook(tx));
        WompiTransaction duplicado = transaccion("evt-consumo-insumos-2", "tx-consumo-insumos-1",
                inicio.getReference(), "APPROVED", inicio.getAmountInCents());
        assertTrue(wompiService.procesarWebhook(duplicado));
        assertEquals(0, new BigDecimal("12").compareTo(inventarioRepository.findById(cinta.getId()).orElseThrow().getStock()));
        assertEquals(0, new BigDecimal("90").compareTo(inventarioRepository.findById(papel.getId()).orElseThrow().getStock()));
    }

    @Test
    void testInsumoSinStockSuficienteHaceRollbackDeReservasDelPedido() {
        Inventario insumo = crearInsumo("Cinta", UnidadMedida.METRO, "4");
        Ramo ramo = crearRamo("Ramo Atomico", 5, "100.00", null, 0);
        consumoService.reemplazar("RAMO", ramo.getId(), List.of(regla(insumo, "3")));

        long pedidosAntes = pedidoRepository.count();
        StockInsuficienteException ex = assertThrows(StockInsuficienteException.class,
                () -> pedidoService.crearPedidoPendiente(requestCatalogo(ramo.getId(), 2)));

        assertEquals(1, ex.getDetalles().size());
        assertEquals("INSUMO", ex.getDetalles().get(0).getRecurso());
        assertEquals(insumo.getId(), ex.getDetalles().get(0).getInventarioId());
        assertEquals(0, new BigDecimal("6").compareTo(
                new BigDecimal(ex.getDetalles().get(0).getSolicitado().toString())));
        assertEquals(0, new BigDecimal("4").compareTo(
                new BigDecimal(ex.getDetalles().get(0).getDisponible().toString())));
        assertEquals("METRO", ex.getDetalles().get(0).getUnidadMedida());
        assertEquals(pedidosAntes, pedidoRepository.count());
        assertEquals(0, reservaInsumoService.reservadoActivo(insumo.getId(), Instant.now()).compareTo(BigDecimal.ZERO));
        assertEquals(0L, reservaStockService.reservadoActivo(ramo.getId(), Instant.now()));
    }

    @Test
    void testSegundoPedidoPierdeContraInsumoYaReservado() {
        Inventario insumo = crearInsumo("Cinta", UnidadMedida.METRO, "4");
        Ramo ramo = crearRamo("Ramo Competencia", 5, "100.00", null, 0);
        consumoService.reemplazar("RAMO", ramo.getId(), List.of(regla(insumo, "3")));

        Pedido primero = pedidoService.crearPedidoPendiente(requestCatalogo(ramo.getId(), 1));
        assertEquals(0, new BigDecimal("3").compareTo(
                reservaInsumoService.reservadoActivo(insumo.getId(), Instant.now())));

        StockInsuficienteException ex = assertThrows(StockInsuficienteException.class,
                () -> pedidoService.crearPedidoPendiente(requestCatalogo(ramo.getId(), 1)));

        assertEquals("INSUMO", ex.getDetalles().get(0).getRecurso());
        assertEquals(0, new BigDecimal("1").compareTo(
                new BigDecimal(ex.getDetalles().get(0).getDisponible().toString())));
        assertEquals(0, new BigDecimal("3").compareTo(
                reservaInsumoService.reservadoActivo(insumo.getId(), Instant.now())));
        assertEquals(EstadoReserva.ACTIVA, reservaInsumo(primero, insumo).getEstado());
    }

    @Test
    void testPagoTardioSinStockInsumoMarcaRevisionSinStockNegativo() {
        Inventario insumo = crearInsumo("Cinta", UnidadMedida.METRO, "2");
        Ramo ramo = crearRamo("Ramo Tardio", 5, "100.00", null, 0);
        consumoService.reemplazar("RAMO", ramo.getId(), List.of(regla(insumo, "2")));

        Pedido tardio = pedidoService.crearPedidoPendiente(requestCatalogo(ramo.getId(), 1));
        ReservaInsumo reservaTardia = reservaInsumo(tardio, insumo);
        expirarReservaInsumo(reservaTardia);
        ReservaStock reservaRamoTardia = reservaRamo(tardio, ramo);
        reservaRamoTardia.setFechaExpiracion(Instant.now().minusSeconds(60));
        reservaStockRepository.saveAndFlush(reservaRamoTardia);
        reservaInsumoService.expirarReservasVencidas();
        reservaStockService.expirarReservasVencidas();

        Pedido oportuno = pedidoService.crearPedidoPendiente(requestCatalogo(ramo.getId(), 1));
        pagarCompleto(oportuno, "tx-oportuno-insumo");
        assertEquals(0, BigDecimal.ZERO.compareTo(inventarioRepository.findById(insumo.getId()).orElseThrow().getStock()));

        pagarCompleto(tardio, "tx-tardio-insumo");

        Pedido conRevision = pedidoRepository.findById(tardio.getId()).orElseThrow();
        assertEquals(Estado.PENDIENTE_DE_ENTREGA, conRevision.getEstado());
        assertEquals(0, conRevision.getMontoPagado().compareTo(new BigDecimal("100.00")));
        assertTrue(conRevision.getRequiereRevision());
        assertNotNull(conRevision.getNotaRevision());
        assertTrue(conRevision.getNotaRevision().contains(insumo.getNombreInventario()));
        assertEquals(0, BigDecimal.ZERO.compareTo(inventarioRepository.findById(insumo.getId()).orElseThrow().getStock()));
    }

    @Test
    void testDeclinadoYCancelacionLiberanReservaDeInsumo() {
        Inventario insumo = crearInsumo("Cinta", UnidadMedida.METRO, "5");
        Ramo ramo = crearRamo("Ramo Liberacion", 2, "100.00", null, 0);
        consumoService.reemplazar("RAMO", ramo.getId(), List.of(regla(insumo, "1")));

        Pedido declinado = pedidoService.crearPedidoPendiente(requestCatalogo(ramo.getId(), 2));
        WompiIniciarResponse inicio = wompiService.iniciarPago(
                declinado.getId(), "PRIMER_PAGO", "http://localhost/pago/resultado", true);
        assertTrue(wompiService.procesarWebhook(transaccion("evt-declinado-insumo", "tx-declinado-insumo",
                inicio.getReference(), "DECLINED", inicio.getAmountInCents())));

        assertEquals(EstadoReserva.LIBERADA, reservaInsumo(declinado, insumo).getEstado());
        assertEquals(0, BigDecimal.ZERO.compareTo(
                reservaInsumoService.reservadoActivo(insumo.getId(), Instant.now())));
        assertEquals(0, new BigDecimal("5").compareTo(inventarioRepository.findById(insumo.getId()).orElseThrow().getStock()));

        Pedido cancelado = pedidoService.crearPedidoPendiente(requestCatalogo(ramo.getId(), 2));
        assertEquals(0, new BigDecimal("2").compareTo(
                reservaInsumoService.reservadoActivo(insumo.getId(), Instant.now())));
        pedidoService.actualizarEstadoPedido(cancelado.getId(), "CANCELADO");
        assertEquals(EstadoReserva.LIBERADA, reservaInsumo(cancelado, insumo).getEstado());
        assertEquals(0, BigDecimal.ZERO.compareTo(
                reservaInsumoService.reservadoActivo(insumo.getId(), Instant.now())));
    }

    @Test
    void testPagoParcialRenuevaReservaYSegundoPagoConsumeInsumo() {
        Inventario insumo = crearInsumo("Cinta", UnidadMedida.METRO, "10");
        Ramo ramo = crearRamo("Ramo Parcial", 3, "100.00", null, 0);
        consumoService.reemplazar("RAMO", ramo.getId(), List.of(regla(insumo, "2")));

        Pedido pedido = pedidoService.crearPedidoPendiente(requestCatalogo(ramo.getId(), 1));
        ReservaInsumo reserva = reservaInsumo(pedido, insumo);
        Instant vencimientoAnterior = Instant.now().plusSeconds(30);
        reserva.setFechaExpiracion(vencimientoAnterior);
        reservaInsumoRepository.saveAndFlush(reserva);

        WompiIniciarResponse primerPago = wompiService.iniciarPago(
                pedido.getId(), "PRIMER_PAGO", "http://localhost/pago/resultado", false);
        assertEquals(5000L, primerPago.getAmountInCents());
        assertTrue(wompiService.procesarWebhook(transaccion("evt-parcial-insumo-1", "tx-parcial-insumo-1",
                primerPago.getReference(), "APPROVED", primerPago.getAmountInCents())));

        ReservaInsumo renovada = reservaInsumo(pedido, insumo);
        assertEquals(EstadoReserva.ACTIVA, renovada.getEstado());
        assertTrue(renovada.getFechaExpiracion().isAfter(vencimientoAnterior));
        assertEquals(0, new BigDecimal("10").compareTo(inventarioRepository.findById(insumo.getId()).orElseThrow().getStock()));

        WompiIniciarResponse segundoPago = wompiService.iniciarPago(
                pedido.getId(), "SEGUNDO_PAGO", "http://localhost/pago/resultado", false);
        assertEquals(5000L, segundoPago.getAmountInCents());
        assertTrue(wompiService.procesarWebhook(transaccion("evt-parcial-insumo-2", "tx-parcial-insumo-2",
                segundoPago.getReference(), "APPROVED", segundoPago.getAmountInCents())));

        assertEquals(Estado.PENDIENTE_DE_ENTREGA, pedidoRepository.findById(pedido.getId()).orElseThrow().getEstado());
        assertEquals(EstadoReserva.CONSUMIDA, reservaInsumo(pedido, insumo).getEstado());
        assertEquals(0, new BigDecimal("8").compareTo(inventarioRepository.findById(insumo.getId()).orElseThrow().getStock()));
    }

    @Test
    void testJobExpiraReservaDeInsumoYLiberaStockVendible() {
        Inventario insumo = crearInsumo("Cinta", UnidadMedida.METRO, "10");
        Ramo ramo = crearRamo("Ramo Expiracion Insumo", 2, "100.00", null, 0);
        consumoService.reemplazar("RAMO", ramo.getId(), List.of(regla(insumo, "1")));

        Pedido pedido = pedidoService.crearPedidoPendiente(requestCatalogo(ramo.getId(), 1));
        ReservaInsumo reserva = reservaInsumo(pedido, insumo);
        expirarReservaInsumo(reserva);

        assertTrue(reservaInsumoService.expirarReservasVencidas() >= 1);

        assertEquals(EstadoReserva.EXPIRADA, reservaInsumo(pedido, insumo).getEstado());
        InventarioDTO dto = inventarioService.obtenerPorId(insumo.getId());
        assertEquals(0, BigDecimal.ZERO.compareTo(dto.getStockReservado()));
        assertEquals(0, new BigDecimal("10").compareTo(dto.getStockVendible()));
        assertTrue(dto.isDisponibleEfectivo());
    }

    @Test
    void testAdicionConRecetaNoReservaStockPropioYAdicionSinRecetaConsumeUnoAUno() {
        Inventario galeria = crearInsumo("Galeria", UnidadMedida.HOJA, "10");
        Inventario tarjeta = crearInsumo("Tarjeta", UnidadMedida.UNIDAD, "5");
        Inventario cinta = crearInsumo("Cinta", UnidadMedida.UNIDAD, "5");
        TipoFlor flor = crearFlor("Rosa", "3000");
        consumoService.reemplazar("ADICION", tarjeta.getId(), List.of(regla(galeria, "0.5")));

        CrearPedidoRequest conDosAdiciones = requestPersonalizado(flor.getId(), 2, tarjeta.getId(), 2);
        conDosAdiciones.setAdiciones(List.of(
                new CrearPedidoRequest.AdicionRequest(tarjeta.getId(), 2),
                new CrearPedidoRequest.AdicionRequest(cinta.getId(), 2)));

        Pedido pedidoDos = pedidoService.crearPedidoPersonalizadoPendiente(conDosAdiciones);

        assertEquals(0, new BigDecimal("1").compareTo(reservaInsumo(pedidoDos, galeria).getCantidad()));
        assertEquals(0, new BigDecimal("2").compareTo(reservaInsumo(pedidoDos, cinta).getCantidad()));
        assertTrue(reservaInsumoRepository.findByPedidoIdAndInventarioId(pedidoDos.getId(), tarjeta.getId()).isEmpty());
        assertEquals(0, BigDecimal.ZERO.compareTo(inventarioService.obtenerPorId(tarjeta.getId()).getStockReservado()));
        assertEquals(0, new BigDecimal("2").compareTo(
                inventarioService.obtenerPorId(cinta.getId()).getStockReservado()));

        pagarCompleto(pedidoDos, "tx-adiciones-insumo");

        assertEquals(0, new BigDecimal("9").compareTo(inventarioRepository.findById(galeria.getId()).orElseThrow().getStock()));
        assertEquals(0, new BigDecimal("3").compareTo(inventarioRepository.findById(cinta.getId()).orElseThrow().getStock()));
        assertEquals(0, new BigDecimal("5").compareTo(inventarioRepository.findById(tarjeta.getId()).orElseThrow().getStock()));
        assertEquals(EstadoReserva.CONSUMIDA, reservaInsumo(pedidoDos, galeria).getEstado());
        assertEquals(EstadoReserva.CONSUMIDA, reservaInsumo(pedidoDos, cinta).getEstado());
    }

    @Test
    void testPedidoPersonalizadoPorCrearPedidoPendienteReservaBaseYFlorMasAdicion() {
        Inventario base = crearInsumo("Base", UnidadMedida.HOJA, "5");
        Inventario cinta = crearInsumo("Cinta", UnidadMedida.METRO, "4");
        Inventario adicion = crearInsumo("Adicion", UnidadMedida.UNIDAD, "10");
        TipoFlor flor = crearFlor("Rosa", "3000");

        consumoService.reemplazar("BASE_PERSONALIZADO", null, List.of(regla(base, "1")));
        consumoService.reemplazar("FLOR", flor.getId(), List.of(regla(cinta, "0.5")));
        consumoService.reemplazar("ADICION", adicion.getId(), List.of(regla(base, "0.5")));

        PedidoRequestDTO request = requestCatalogo(flor.getId(), 1);
        request.setItems(null);
        request.setTipoPedido("PERSONALIZADO");
        request.setFechaEntrega(LocalDate.now().plusDays(10));
        request.setFloresPersonalizadas(List.of(
                new CrearPedidoRequest.ItemFlorRequest(flor.getId(), null, 2)));
        PedidoRequestDTO.AdicionRequest adi = new PedidoRequestDTO.AdicionRequest();
        adi.setInventarioId(adicion.getId());
        adi.setCantidad(1);
        request.setAdicionesPersonalizadas(List.of(adi));

        Pedido pedido = pedidoService.crearPedidoPendiente(request);

        assertEquals(0, new BigDecimal("1.5").compareTo(reservaInsumo(pedido, base).getCantidad()));
        assertEquals(0, new BigDecimal("1.0").compareTo(reservaInsumo(pedido, cinta).getCantidad()));
        assertTrue(reservaInsumoRepository.findByPedidoIdAndInventarioId(pedido.getId(), adicion.getId()).isEmpty());
        assertEquals(0, new BigDecimal("1.5").compareTo(
                reservaInsumoService.reservadoActivo(base.getId(), Instant.now())));
    }

    @Test
    void testStockIlimitadoNoGeneraReservaNiDescuento() {
        Inventario ilimitado = crearInsumo("Ilimitado", UnidadMedida.UNIDAD, null);
        Ramo ramo = crearRamo("Ramo Ilimitado", 5, "100.00", null, 0);
        consumoService.reemplazar("RAMO", ramo.getId(), List.of(regla(ilimitado, "2")));

        Pedido pedido = pedidoService.crearPedidoPendiente(requestCatalogo(ramo.getId(), 1));
        assertTrue(reservaInsumoRepository.findByPedidoIdOrderByInventarioIdAsc(pedido.getId()).isEmpty());

        pagarCompleto(pedido, "tx-ilimitado-insumo");

        assertNull(inventarioRepository.findById(ilimitado.getId()).orElseThrow().getStock());
        assertEquals(Estado.PENDIENTE_DE_ENTREGA, pedidoRepository.findById(pedido.getId()).orElseThrow().getEstado());
    }

    @Test
    void testAdminBloqueaStockMenorReservadoYCambioUnidadConReservaActiva() {
        Inventario insumo = crearInsumo("Cinta", UnidadMedida.METRO, "10");
        Ramo ramo = crearRamo("Ramo Admin Insumo", 5, "100.00", null, 0);
        consumoService.reemplazar("RAMO", ramo.getId(), List.of(regla(insumo, "1")));

        Pedido pedido = pedidoService.crearPedidoPendiente(requestCatalogo(ramo.getId(), 3));
        InventarioDTO dto = inventarioService.obtenerPorId(insumo.getId());
        assertEquals(0, new BigDecimal("3").compareTo(dto.getStockReservado()));
        assertEquals(0, new BigDecimal("7").compareTo(dto.getStockVendible()));

        InventarioDTO stockMenor = inventarioService.obtenerPorId(insumo.getId());
        stockMenor.setStock(new BigDecimal("2"));
        ValidacionException exStock = assertThrows(ValidacionException.class,
                () -> inventarioService.actualizar(insumo.getId(), stockMenor));
        assertTrue(exStock.getMessage().contains("reservado"));

        InventarioDTO cambioUnidad = inventarioService.obtenerPorId(insumo.getId());
        cambioUnidad.setUnidadMedida(UnidadMedida.UNIDAD);
        ValidacionException exUnidad = assertThrows(ValidacionException.class,
                () -> inventarioService.actualizar(insumo.getId(), cambioUnidad));
        assertTrue(exUnidad.getMessage().contains("recetas o reservas activas"));

        Inventario persistido = inventarioRepository.findById(insumo.getId()).orElseThrow();
        assertEquals(0, new BigDecimal("10").compareTo(persistido.getStock()));
        assertEquals(UnidadMedida.METRO, persistido.getUnidadMedida());
        assertEquals(EstadoReserva.ACTIVA, reservaInsumo(pedido, insumo).getEstado());
        assertFalse(reservaInsumoRepository.findByPedidoIdOrderByInventarioIdAsc(pedido.getId()).isEmpty());
    }
}
