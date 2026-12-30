package flores.eternas.backend.services;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import flores.eternas.backend.dto.CrearPedidoRequest;
import flores.eternas.backend.dto.InventarioDTO;
import flores.eternas.backend.dto.PedidoRequestDTO;
import flores.eternas.backend.dto.RamoInsumoDTO;
import flores.eternas.backend.dto.RamoRequestDTO;
import flores.eternas.backend.dto.RamoResponseDTO;
import flores.eternas.backend.exception.ValidacionException;
import flores.eternas.backend.model.CategoriaRamo;
import flores.eternas.backend.model.Inventario;
import flores.eternas.backend.model.Pedido;
import flores.eternas.backend.model.TipoFlor;
import flores.eternas.backend.model.TipoFlorPrecio;
import flores.eternas.backend.model.enums.Estado;
import flores.eternas.backend.model.enums.TipoInsumo;
import flores.eternas.backend.model.enums.UnidadMedida;
import flores.eternas.backend.repository.CategoriaRamoRepository;
import flores.eternas.backend.repository.InventarioRepository;
import flores.eternas.backend.repository.PedidoRepository;
import flores.eternas.backend.repository.RamoRepository;
import flores.eternas.backend.repository.TipoFlorPrecioRepository;
import flores.eternas.backend.repository.TipoFlorRepository;

/**
 * Pruebas del descuento de insumos al publicar ramos y de la limpieza de
 * recetas por flor/adicion/base personalizado.
 *
 * @author santiago
 */
@SpringBootTest
@ActiveProfiles("test")
class RamoInsumoStockIntegrationTest {

    @Autowired
    private RamoService ramoService;

    @Autowired
    private InventarioService inventarioService;

    @Autowired
    private PedidoService pedidoService;

    @Autowired
    private ReservaInsumoService reservaInsumoService;

    @Autowired
    private CategoriaRamoRepository categoriaRamoRepository;

    @Autowired
    private InventarioRepository inventarioRepository;

    @Autowired
    private RamoRepository ramoRepository;

    @Autowired
    private PedidoRepository pedidoRepository;

    @Autowired
    private TipoFlorRepository tipoFlorRepository;

    @Autowired
    private TipoFlorPrecioRepository tipoFlorPrecioRepository;

    private String sufijo = "-" + System.nanoTime();

    private CategoriaRamo categoria() {
        CategoriaRamo c = new CategoriaRamo();
        c.setDescripcionCategoriaRamo("Cat" + sufijo);
        return categoriaRamoRepository.save(c);
    }

    private Inventario insumo(String nombre, UnidadMedida unidad, String stock, TipoInsumo tipo) {
        Inventario i = new Inventario();
        i.setNombreInventario(nombre + sufijo + "-" + System.nanoTime());
        i.setDescripcionInventario("Insumo prueba");
        i.setUnidadMedida(unidad);
        i.setStock(stock != null ? new BigDecimal(stock) : null);
        i.setPrecioCosto(new BigDecimal("1000"));
        i.setPrecioVenta(tipo == TipoInsumo.ADICION ? new BigDecimal("2000") : null);
        i.setTipo(tipo);
        i.setEstado(Estado.DISPONIBLE);
        return inventarioRepository.save(i);
    }

    private RamoInsumoDTO regla(Inventario insumo, String cantidad) {
        return new RamoInsumoDTO(null, insumo.getId(), insumo.getNombreInventario(),
                insumo.getUnidadMedida(), new BigDecimal(cantidad), null);
    }

    private RamoRequestDTO ramoDto(CategoriaRamo cat, String nombre, int stock, boolean publicado,
                                   List<RamoInsumoDTO> insumos, List<Long> adicionesIds) {
        RamoRequestDTO dto = new RamoRequestDTO();
        dto.setNombreRamo(nombre + sufijo);
        dto.setPrecioRamo(new BigDecimal("50000"));
        dto.setDescripcionRamo("Ramo prueba");
        dto.setFotoRamo("");
        dto.setIdCategoriaRamo(cat.getId());
        dto.setDisponible(publicado);
        dto.setStock(stock);
        dto.setDetallesRamo(List.of());
        dto.setColoresIds(List.of());
        dto.setAdicionesIds(adicionesIds);
        dto.setInsumos(insumos);
        return dto;
    }

    private BigDecimal stock(Inventario insumo) {
        return inventarioRepository.findById(insumo.getId()).orElseThrow().getStock();
    }

    private void assertStock(String esperado, BigDecimal actual) {
        assertEquals(0, new BigDecimal(esperado).compareTo(actual),
                "Stock esperado " + esperado + " pero fue " + actual);
    }

    @Test
    void publicarRamoDescuentaInsumosPorStock() {
        CategoriaRamo cat = categoria();
        Inventario fomi = insumo("Fomi", UnidadMedida.PLIEGO, "3", TipoInsumo.INSUMO);

        RamoResponseDTO ramo = ramoService.crear(ramoDto(cat, "Ramo Girasol", 10, true,
                List.of(regla(fomi, "0.05")), List.of()));

        assertStock("2.5", stock(fomi));
        assertEquals(1, ramo.getInsumos().size());
        assertEquals(0, new BigDecimal("0.05").compareTo(ramo.getInsumos().get(0).getCantidad()));
    }

    @Test
    void venderRamoSoloDescuentaStockDeRamoNoInsumos() {
        CategoriaRamo cat = categoria();
        Inventario fomi = insumo("Fomi Venta", UnidadMedida.PLIEGO, "3", TipoInsumo.INSUMO);
        RamoResponseDTO ramo = ramoService.crear(ramoDto(cat, "Ramo Venta", 10, true,
                List.of(regla(fomi, "0.05")), List.of()));
        assertStock("2.5", stock(fomi));

        PedidoRequestDTO request = new PedidoRequestDTO();
        request.setNombreCliente("Cliente Prueba");
        request.setEmailCliente("cliente@test.com");
        request.setDireccionEntrega("Calle 1 #2-3");
        request.setFechaEntrega(LocalDate.now());
        request.setCiudad("Palmira");
        request.setRegion("Valle del Cauca");
        request.setTipoPedido("CATALOGO");
        request.setTipoPago("COMPLETO");
        PedidoRequestDTO.ItemPedidoDTO item = new PedidoRequestDTO.ItemPedidoDTO();
        item.setIdRamo(ramo.getId());
        item.setCantidad(2);
        request.setItems(List.of(item));

        Pedido pedido = pedidoService.crearPedidoPendiente(request);
        assertStock("2.5", stock(fomi));
        assertEquals(10, ramoRepository.findById(ramo.getId()).orElseThrow().getStock());
        assertEquals(8, ramoService.obtenerPorId(ramo.getId()).getStockVendible());

        pedidoService.actualizarEstadoPedido(pedido.getId(), "CANCELADO");
        assertStock("2.5", stock(fomi));
        assertEquals(10, ramoRepository.findById(ramo.getId()).orElseThrow().getStock());
        assertEquals(10, ramoService.obtenerPorId(ramo.getId()).getStockVendible());
    }

    @Test
    void actualizarStockAjustaSoloDiferenciaDeInsumos() {
        CategoriaRamo cat = categoria();
        Inventario fomi = insumo("Fomi Ajuste", UnidadMedida.PLIEGO, "3", TipoInsumo.INSUMO);
        RamoResponseDTO ramo = ramoService.crear(ramoDto(cat, "Ramo Ajuste", 10, true,
                List.of(regla(fomi, "0.05")), List.of()));
        assertStock("2.5", stock(fomi));

        ramoService.actualizar(ramo.getId(), ramoDto(cat, "Ramo Ajuste", 12, true,
                List.of(regla(fomi, "0.05")), List.of()));
        assertStock("2.4", stock(fomi));

        ramoService.actualizar(ramo.getId(), ramoDto(cat, "Ramo Ajuste", 8, true,
                List.of(regla(fomi, "0.05")), List.of()));
        assertStock("2.6", stock(fomi));
    }

    @Test
    void ocultarYEliminarRamoDevuelvenInsumosNoVendidos() {
        CategoriaRamo cat = categoria();
        Inventario fomi = insumo("Fomi Ocultar", UnidadMedida.PLIEGO, "3", TipoInsumo.INSUMO);
        RamoResponseDTO ramo = ramoService.crear(ramoDto(cat, "Ramo Ocultar", 10, true,
                List.of(regla(fomi, "0.05")), List.of()));
        assertStock("2.5", stock(fomi));

        ramoService.actualizar(ramo.getId(), ramoDto(cat, "Ramo Ocultar", 10, false,
                List.of(regla(fomi, "0.05")), List.of()));
        assertStock("3", stock(fomi));

        ramoService.actualizar(ramo.getId(), ramoDto(cat, "Ramo Ocultar", 10, true,
                List.of(regla(fomi, "0.05")), List.of()));
        assertStock("2.5", stock(fomi));

        ramoService.eliminar(ramo.getId());
        assertStock("3", stock(fomi));
    }

    @Test
    void stockInsuficienteRechazaPublicarRamo() {
        CategoriaRamo cat = categoria();
        Inventario fomi = insumo("Fomi Escaso", UnidadMedida.PLIEGO, "0.1", TipoInsumo.INSUMO);
        long ramosAntes = ramoRepository.count();

        assertThrows(ValidacionException.class, () -> ramoService.crear(
                ramoDto(cat, "Ramo Escaso", 5, true, List.of(regla(fomi, "0.05")), List.of())));

        assertStock("0.1", stock(fomi));
        assertEquals(ramosAntes, ramoRepository.count());
    }

    @Test
    void cambiarUnidadInsumoUsadoEnRamoSeBloqueaConMensajeClaro() {
        CategoriaRamo cat = categoria();
        Inventario fomi = insumo("Fomi Unidad", UnidadMedida.PLIEGO, "3", TipoInsumo.INSUMO);
        RamoResponseDTO ramo = ramoService.crear(ramoDto(cat, "Ramo Unidad", 10, true,
                List.of(regla(fomi, "0.05")), List.of()));

        InventarioDTO cambio = inventarioService.obtenerPorId(fomi.getId());
        assertEquals(1, cambio.getRamosQueUsan().size());
        assertEquals(ramo.getNombreRamo(), cambio.getRamosQueUsan().get(0));
        cambio.setUnidadMedida(UnidadMedida.HOJA);

        ValidacionException ex = assertThrows(ValidacionException.class,
                () -> inventarioService.actualizar(fomi.getId(), cambio));
        assertTrue(ex.getMessage().contains(ramo.getNombreRamo()));

        ramoService.actualizar(ramo.getId(), ramoDto(cat, "Ramo Unidad", 10, true,
                List.of(), List.of()));
        InventarioDTO sinUso = inventarioService.obtenerPorId(fomi.getId());
        assertTrue(sinUso.getRamosQueUsan().isEmpty());
        sinUso.setUnidadMedida(UnidadMedida.HOJA);
        assertDoesNotThrow(() -> inventarioService.actualizar(fomi.getId(), sinUso));
    }

    @Test
    void adicionesDescuentanSuPropioStockEnPersonalizado() {
        TipoFlor flor = new TipoFlor();
        flor.setDescripcionFlor("Flor" + sufijo);
        flor.setPrecioUnidad(new BigDecimal("3000"));
        flor.setPorcentajePorMayor(BigDecimal.ZERO);
        flor = tipoFlorRepository.save(flor);
        TipoFlorPrecio tier = new TipoFlorPrecio();
        tier.setTipoFlor(flor);
        tier.setCantidad(1);
        tier.setPrecio(new BigDecimal("3000"));
        tipoFlorPrecioRepository.save(tier);

        Inventario adicion = insumo("Adicion", UnidadMedida.UNIDAD, "5", TipoInsumo.ADICION);
        CrearPedidoRequest request = new CrearPedidoRequest();
        request.setNombreCliente("Cliente Prueba");
        request.setEmailCliente("cliente@test.com");
        request.setDireccionEntrega("Calle 1 #2-3");
        request.setFechaEntrega(LocalDate.now().plusDays(10).toString());
        request.setFlores(List.of(new CrearPedidoRequest.ItemFlorRequest(flor.getId(), null, 1)));
        request.setAdiciones(List.of(new CrearPedidoRequest.AdicionRequest(adicion.getId(), 2)));

        Pedido pedido = pedidoService.crearPedidoPersonalizadoPendiente(request);
        assertStock("5", stock(adicion));
        assertEquals(0, new BigDecimal("2").compareTo(
                reservaInsumoService.reservadoActivo(adicion.getId(), java.time.Instant.now())));

        reservaInsumoService.consumirReservasPedido(pedido.getId());
        assertStock("3", stock(adicion));
    }
}
