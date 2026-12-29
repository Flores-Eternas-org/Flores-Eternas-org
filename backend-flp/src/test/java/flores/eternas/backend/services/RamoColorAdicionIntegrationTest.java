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

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import flores.eternas.backend.dto.ConsumoEstandarDTO;
import flores.eternas.backend.dto.PedidoRequestDTO;
import flores.eternas.backend.dto.PedidoResponseDTO;
import flores.eternas.backend.dto.RamoAdicionDTO;
import flores.eternas.backend.dto.RamoDetalleDTO;
import flores.eternas.backend.dto.RamoRequestDTO;
import flores.eternas.backend.dto.RamoResponseDTO;
import flores.eternas.backend.exception.ValidacionException;
import flores.eternas.backend.model.CategoriaRamo;
import flores.eternas.backend.model.ColorFlor;
import flores.eternas.backend.model.DetallePedido;
import flores.eternas.backend.model.DetallePedidoAdicion;
import flores.eternas.backend.model.Inventario;
import flores.eternas.backend.model.Pedido;
import flores.eternas.backend.model.ReservaInsumo;
import flores.eternas.backend.model.enums.Estado;
import flores.eternas.backend.model.enums.UnidadMedida;
import flores.eternas.backend.repository.CategoriaRamoRepository;
import flores.eternas.backend.repository.ColorFlorRepository;
import flores.eternas.backend.repository.DetallePedidoAdicionRepository;
import flores.eternas.backend.repository.DetallePedidoRepository;
import flores.eternas.backend.repository.InventarioRepository;
import flores.eternas.backend.repository.PedidoRepository;
import flores.eternas.backend.repository.ReservaInsumoRepository;
import jakarta.persistence.EntityNotFoundException;

/**
 * Pruebas de colores y adiciones configurables en ramos y su aplicacion en pedidos de catalogo.
 * @author santiago
 */
@SpringBootTest
@ActiveProfiles("test")
class RamoColorAdicionIntegrationTest {

    @Autowired
    private RamoService ramoService;

    @Autowired
    private PedidoService pedidoService;

    @Autowired
    private InventarioService inventarioService;

    @Autowired
    private ConsumoEstandarService consumoEstandarService;

    @Autowired
    private ReservaInsumoService reservaInsumoService;

    @Autowired
    private CategoriaRamoRepository categoriaRamoRepository;

    @Autowired
    private ColorFlorRepository colorFlorRepository;

    @Autowired
    private InventarioRepository inventarioRepository;

    @Autowired
    private PedidoRepository pedidoRepository;

    @Autowired
    private DetallePedidoRepository detallePedidoRepository;

    @Autowired
    private DetallePedidoAdicionRepository detallePedidoAdicionRepository;

    @Autowired
    private ReservaInsumoRepository reservaInsumoRepository;

    private String sufijo;
    private final List<Long> adicionesConReceta = new ArrayList<>();

    @BeforeEach
    void setUp() {
        sufijo = "-" + System.nanoTime();
    }

    @AfterEach
    void tearDown() {
        for (Long adicionId : adicionesConReceta) {
            consumoEstandarService.reemplazar("ADICION", adicionId, List.of());
        }
        adicionesConReceta.clear();
    }

    private CategoriaRamo crearCategoria() {
        CategoriaRamo categoria = new CategoriaRamo();
        categoria.setDescripcionCategoriaRamo("Categoria" + sufijo);
        return categoriaRamoRepository.save(categoria);
    }

    private ColorFlor crearColor(String nombre) {
        ColorFlor color = new ColorFlor();
        color.setDescripcionColor(nombre + sufijo);
        return colorFlorRepository.save(color);
    }

    private Inventario crearInsumo(String nombre, UnidadMedida unidad, String stock, String precioCosto, String precioVenta) {
        Inventario insumo = new Inventario();
        insumo.setNombreInventario(nombre + sufijo);
        insumo.setDescripcionInventario("Insumo de prueba");
        insumo.setUnidadMedida(unidad);
        insumo.setStock(stock != null ? new BigDecimal(stock) : null);
        insumo.setPrecioCosto(new BigDecimal(precioCosto));
        insumo.setPrecioVenta(precioVenta != null ? new BigDecimal(precioVenta) : null);
        insumo.setEstado(Estado.DISPONIBLE);
        return inventarioRepository.save(insumo);
    }

    private RamoRequestDTO ramoDto(CategoriaRamo categoria, String nombre, String precio,
                                   List<Long> coloresIds, List<Long> adicionesIds) {
        RamoRequestDTO dto = new RamoRequestDTO();
        dto.setNombreRamo(nombre + sufijo);
        dto.setPrecioRamo(new BigDecimal(precio));
        dto.setDescripcionRamo("Ramo de prueba");
        dto.setFotoRamo("");
        dto.setIdCategoriaRamo(categoria.getId());
        dto.setDisponible(true);
        dto.setStock(10);
        dto.setDetallesRamo(List.of());
        dto.setColoresIds(coloresIds);
        dto.setAdicionesIds(adicionesIds);
        return dto;
    }

    private PedidoRequestDTO.AdicionRequest adicionReq(Long inventarioId, Integer cantidad) {
        PedidoRequestDTO.AdicionRequest req = new PedidoRequestDTO.AdicionRequest();
        req.setInventarioId(inventarioId);
        req.setCantidad(cantidad);
        return req;
    }

    private PedidoRequestDTO pedidoRequest(Long ramoId, int cantidad, Long colorId,
                                           List<PedidoRequestDTO.AdicionRequest> adiciones) {
        PedidoRequestDTO request = new PedidoRequestDTO();
        request.setNombreCliente("Cliente Prueba");
        request.setEmailCliente(null);
        request.setDireccionEntrega("Calle 1 #2-3");
        request.setFechaEntrega(LocalDate.now());
        request.setCiudad("Palmira");
        request.setRegion("Valle del Cauca");
        request.setTipoPedido("CATALOGO");
        request.setTipoPago("COMPLETO");

        PedidoRequestDTO.ItemPedidoDTO item = new PedidoRequestDTO.ItemPedidoDTO();
        item.setIdRamo(ramoId);
        item.setCantidad(cantidad);
        item.setColorId(colorId);
        item.setAdiciones(adiciones);
        request.setItems(List.of(item));
        return request;
    }

    @Test
    void testCrearYActualizarRamoConColoresYAdiciones() {
        CategoriaRamo categoria = crearCategoria();
        ColorFlor rojo = crearColor("Rojo");
        ColorFlor azul = crearColor("Azul");
        Inventario tarjeta = crearInsumo("Tarjeta", UnidadMedida.UNIDAD, "10", "1000", "2500");

        RamoResponseDTO creado = ramoService.crear(ramoDto(categoria, "Ramo Configurado", "50000",
                List.of(rojo.getId(), rojo.getId(), azul.getId()), List.of(tarjeta.getId())));

        assertEquals(2, creado.getColores().size());
        assertEquals(1, creado.getAdiciones().size());
        RamoAdicionDTO adicion = creado.getAdiciones().get(0);
        assertEquals(tarjeta.getId(), adicion.getInventarioId());
        assertEquals(tarjeta.getNombreInventario(), adicion.getNombre());
        assertEquals(0, new BigDecimal("2500").compareTo(adicion.getPrecioVenta()));
        assertEquals(UnidadMedida.UNIDAD, adicion.getUnidadMedida());
        assertTrue(adicion.isDisponibleEfectivo());

        RamoDetalleDTO detalle = ramoService.obtenerDetalle(creado.getId());
        assertNotNull(detalle);
        assertEquals(2, detalle.getColores().size());
        assertEquals(1, detalle.getAdiciones().size());

        RamoResponseDTO actualizado = ramoService.actualizar(creado.getId(), ramoDto(categoria,
                "Ramo Configurado", "50000", List.of(azul.getId()), List.of()));
        assertEquals(1, actualizado.getColores().size());
        assertEquals(azul.getId(), actualizado.getColores().get(0).getId());
        assertTrue(actualizado.getAdiciones().isEmpty());
    }

    @Test
    void testRamoRechazaColorOAdicionInexistente() {
        CategoriaRamo categoria = crearCategoria();

        assertThrows(EntityNotFoundException.class, () -> ramoService.crear(ramoDto(categoria,
                "Ramo Color Invalido", "50000", List.of(999999999L), List.of())));
        assertThrows(EntityNotFoundException.class, () -> ramoService.crear(ramoDto(categoria,
                "Ramo Adicion Invalida", "50000", List.of(), List.of(999999999L))));
    }

    @Test
    void testAdicionSinStockSeMarcaNoDisponibleEnElRamo() {
        CategoriaRamo categoria = crearCategoria();
        ColorFlor rojo = crearColor("Rojo");
        Inventario tarjeta = crearInsumo("Tarjeta Agotable", UnidadMedida.UNIDAD, "1", "1000", "2500");
        RamoResponseDTO ramo = ramoService.crear(ramoDto(categoria, "Ramo Agotable", "50000",
                List.of(rojo.getId()), List.of(tarjeta.getId())));
        assertTrue(ramo.getAdiciones().get(0).isDisponibleEfectivo());

        tarjeta.setStock(BigDecimal.ZERO);
        inventarioRepository.save(tarjeta);

        RamoResponseDTO despues = ramoService.obtenerPorId(ramo.getId());
        assertFalse(despues.getAdiciones().get(0).isDisponibleEfectivo());
    }

    @Test
    void testPedidoCatalogoConColorYAdicionCalculaPrecioPersisteYReservaStock() {
        CategoriaRamo categoria = crearCategoria();
        ColorFlor rojo = crearColor("Rojo");
        Inventario tarjeta = crearInsumo("Tarjeta", UnidadMedida.UNIDAD, "10", "1000", "2500");
        RamoResponseDTO ramo = ramoService.crear(ramoDto(categoria, "Ramo con Adicion", "50000",
                List.of(rojo.getId()), List.of(tarjeta.getId())));

        Pedido pedido = pedidoService.crearPedidoPendiente(pedidoRequest(ramo.getId(), 2, rojo.getId(),
                List.of(adicionReq(tarjeta.getId(), 1))));

        assertEquals(0, new BigDecimal("105000").compareTo(pedido.getTotalPedido()));
        assertEquals(0, new BigDecimal("2").compareTo(
                reservaInsumoService.reservadoActivo(tarjeta.getId(), Instant.now())));

        PedidoResponseDTO response = pedidoService.obtenerPedido(pedido.getId());
        assertEquals(1, response.getItems().size());
        PedidoResponseDTO.ItemPedidoDTO item = response.getItems().get(0);
        assertEquals("Rojo" + sufijo, item.getColorRamo());
        assertEquals(1, item.getAdiciones().size());
        assertEquals(tarjeta.getNombreInventario(), item.getAdiciones().get(0).getNombre());
        assertEquals(2, item.getAdiciones().get(0).getCantidad());
        assertEquals(0, new BigDecimal("2500").compareTo(item.getAdiciones().get(0).getPrecioUnitario()));
        assertEquals(0, new BigDecimal("5000").compareTo(item.getAdiciones().get(0).getSubtotal()));

        List<DetallePedido> detalles = detallePedidoRepository.findByPedidoId(pedido.getId());
        assertEquals(1, detalles.size());
        assertEquals("Rojo" + sufijo, detalles.get(0).getColorRamo());
        List<DetallePedidoAdicion> adiciones = detallePedidoAdicionRepository
                .findByDetallePedidoIdOrderByIdAsc(detalles.get(0).getId());
        assertEquals(1, adiciones.size());
        assertEquals(2, adiciones.get(0).getCantidad());
        assertEquals(0, new BigDecimal("5000").compareTo(adiciones.get(0).getSubtotal()));

        pedidoService.actualizarEstadoPedido(pedido.getId(), "CANCELADO");
        assertEquals(0, BigDecimal.ZERO.compareTo(
                reservaInsumoService.reservadoActivo(tarjeta.getId(), Instant.now())));
    }

    @Test
    void testPedidoRechazaColorOAdicionNoConfiguradosParaElRamo() {
        CategoriaRamo categoria = crearCategoria();
        ColorFlor rojo = crearColor("Rojo");
        ColorFlor azul = crearColor("Azul");
        Inventario tarjeta = crearInsumo("Tarjeta", UnidadMedida.UNIDAD, "10", "1000", "2500");
        Inventario corona = crearInsumo("Corona", UnidadMedida.UNIDAD, "10", "5000", "8000");
        RamoResponseDTO ramo = ramoService.crear(ramoDto(categoria, "Ramo Restringido", "50000",
                List.of(rojo.getId()), List.of(tarjeta.getId())));
        long pedidosAntes = pedidoRepository.count();

        ValidacionException colorEx = assertThrows(ValidacionException.class,
                () -> pedidoService.crearPedidoPendiente(pedidoRequest(ramo.getId(), 1, azul.getId(), List.of())));
        assertTrue(colorEx.getMessage().contains("El color seleccionado no está disponible para este ramo."));
        assertEquals(pedidosAntes, pedidoRepository.count());

        ValidacionException adicionEx = assertThrows(ValidacionException.class,
                () -> pedidoService.crearPedidoPendiente(pedidoRequest(ramo.getId(), 1, rojo.getId(),
                        List.of(adicionReq(corona.getId(), 1)))));
        assertTrue(adicionEx.getMessage().contains("La adición seleccionada no está disponible para este ramo."));
        assertEquals(pedidosAntes, pedidoRepository.count());

        assertThrows(ValidacionException.class,
                () -> pedidoService.crearPedidoPendiente(pedidoRequest(ramo.getId(), 1, rojo.getId(),
                        List.of(adicionReq(tarjeta.getId(), 0)))));
        assertEquals(pedidosAntes, pedidoRepository.count());
    }

    @Test
    void testAdicionConRecetaReservaYConsumeInsumosDeLaReceta() {
        CategoriaRamo categoria = crearCategoria();
        Inventario cinta = crearInsumo("Cinta", UnidadMedida.GRAMO, "5", "100", "200");
        Inventario adicionReceta = crearInsumo("Moño Con Receta", UnidadMedida.UNIDAD, "10", "1000", "3000");
        consumoEstandarService.reemplazar("ADICION", adicionReceta.getId(), List.of(
                new ConsumoEstandarDTO.ReglaRequest(cinta.getId(), new BigDecimal("0.5"), null)));
        adicionesConReceta.add(adicionReceta.getId());

        RamoResponseDTO ramo = ramoService.crear(ramoDto(categoria, "Ramo Con Receta", "50000",
                List.of(), List.of(adicionReceta.getId())));

        Pedido pedido = pedidoService.crearPedidoPendiente(pedidoRequest(ramo.getId(), 2, null,
                List.of(adicionReq(adicionReceta.getId(), 1))));
        assertEquals(0, new BigDecimal("106000").compareTo(pedido.getTotalPedido()));

        ReservaInsumo reservaCinta = reservaInsumoRepository
                .findByPedidoIdAndInventarioId(pedido.getId(), cinta.getId())
                .orElseThrow(() -> new AssertionError("Se esperaba reserva del insumo de la receta"));
        assertEquals(0, new BigDecimal("1").compareTo(reservaCinta.getCantidad()));
        assertTrue(reservaInsumoRepository
                .findByPedidoIdAndInventarioId(pedido.getId(), adicionReceta.getId()).isEmpty());

        reservaInsumoService.consumirReservasPedido(pedido.getId());
        Inventario cintaDespues = inventarioRepository.findById(cinta.getId()).orElseThrow();
        Inventario adicionDespues = inventarioRepository.findById(adicionReceta.getId()).orElseThrow();
        assertEquals(0, new BigDecimal("4").compareTo(cintaDespues.getStock()));
        assertEquals(0, new BigDecimal("10").compareTo(adicionDespues.getStock()));
    }

    @Test
    void testValidarStockSinConflictosNoCreaPedidoNiReservas() {
        CategoriaRamo categoria = crearCategoria();
        Inventario tarjeta = crearInsumo("Tarjeta Validar", UnidadMedida.UNIDAD, "10", "1000", "2500");
        RamoResponseDTO ramo = ramoService.crear(ramoDto(categoria, "Ramo Validar", "50000",
                List.of(), List.of(tarjeta.getId())));
        long pedidosAntes = pedidoRepository.count();

        var conflictos = pedidoService.validarStockPedido(pedidoRequest(ramo.getId(), 2, null,
                List.of(adicionReq(tarjeta.getId(), 1))));

        assertTrue(conflictos.isEmpty());
        assertEquals(pedidosAntes, pedidoRepository.count());
        assertEquals(0, BigDecimal.ZERO.compareTo(
                reservaInsumoService.reservadoActivo(tarjeta.getId(), Instant.now())));
    }

    @Test
    void testValidarStockDetectaConflictoDeInsumoConUnidad() {
        CategoriaRamo categoria = crearCategoria();
        Inventario tarjeta = crearInsumo("Tarjeta Escasa", UnidadMedida.UNIDAD, "1", "1000", "2500");
        RamoResponseDTO ramo = ramoService.crear(ramoDto(categoria, "Ramo Escaso", "50000",
                List.of(), List.of(tarjeta.getId())));
        long pedidosAntes = pedidoRepository.count();

        var conflictos = pedidoService.validarStockPedido(pedidoRequest(ramo.getId(), 2, null,
                List.of(adicionReq(tarjeta.getId(), 1))));

        assertEquals(1, conflictos.size());
        var conflicto = conflictos.get(0);
        assertEquals("INSUMO", conflicto.getRecurso());
        assertEquals(tarjeta.getId(), conflicto.getInventarioId());
        assertEquals(tarjeta.getNombreInventario(), conflicto.getNombre());
        assertEquals(0, new BigDecimal("2").compareTo(new BigDecimal(conflicto.getSolicitado().toString())));
        assertEquals(0, new BigDecimal("1").compareTo(new BigDecimal(conflicto.getDisponible().toString())));
        assertEquals("UNIDAD", conflicto.getUnidadMedida());
        assertEquals(pedidosAntes, pedidoRepository.count());
        assertEquals(0, BigDecimal.ZERO.compareTo(
                reservaInsumoService.reservadoActivo(tarjeta.getId(), Instant.now())));
    }
}
